package com.mythicpowers.chat;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The ears of the powers (2.5.0): it turns what players say into their microphone into text, so that they can talk to their
 * power with their voice.
 * <p>
 * A plugin can't open anybody's microphone. The mod Simple Voice Chat does that, and VoiceHook gets the sound from there. This
 * class cuts it into sentences and lets a free program on the server itself (Vosk) turn them into text. Most of what players say
 * is not for their power, so it only listens to the beginning of a sentence, unless their power's name is in it or they are in a
 * conversation with it. Nothing of what anybody says is kept or sent anywhere.
 * <p>
 * All of that happens on threads of its own, never on the server's main thread. Like Brain this class knows nothing about
 * Minecraft: what it understands goes to PowerChat, which decides whether it was meant for the power.
 */
final class Hearing {

    /** Simple Voice Chat sends 48,000 samples a second, in packets of 20 milliseconds. */
    static final int RATE = 48_000;

    /** Something that understands speech (Vosk). Closing it gives all of its memory back. */
    interface Ears extends AutoCloseable {
        /** One more ear: for every player who is talking at the same time there is one. */
        Ear ear() throws Exception;
    }

    /** It listens to one player at a time, and only one thread at a time may use it. */
    interface Ear {
        /** Listens to the next piece. True if a sentence has just ended: sentence() is what it was. */
        boolean accept(short[] sound, int length) throws Exception;

        String sentence() throws Exception;

        /** What it has understood so far of a sentence that isn't over. */
        String partial() throws Exception;

        /** The speaker has stopped: everything since the last sentence. After that it is ready for somebody else. */
        String rest() throws Exception;
    }

    /** Where the ears come from (SpeechFiles). */
    interface Library {
        /** Why this computer can't have any, or null. */
        String unsupported();

        /** True if everything that is needed is here already. */
        boolean ready();

        void prepare(IntConsumer percent) throws IOException, InterruptedException;

        Ears open() throws Exception;

        /** What an admin can do if prepare doesn't work. */
        String byHand();
    }

    /** The voice chat (VoiceHook). */
    interface Link {
        Unpacker unpacker();

        /** How many blocks away players still hear each other. */
        double distance();

        Mic mic(UUID player);
    }

    /** NONE = the player doesn't have the mod, OFF = they have it, but it isn't connected or they switched it off. */
    enum Mic { NONE, OFF, ON }

    /** Turns the packets of one player into sound. */
    interface Unpacker {
        short[] unpack(byte[] packet);

        void reset();

        void close();
    }

    /**
     * Something a player said that may have been meant for their power.
     *
     * @param text  the words, in small letters and without marks
     * @param open  they were in a conversation with it when they began to say it. If not, its name is somewhere in the text
     * @param group they said it to a voice group, so others hear it wherever they are
     */
    record Said(UUID player, String text, boolean open, boolean group) {}

    /** ASLEEP = everything is there, but nobody with a microphone is online. */
    enum State { OFF, DOWNLOADING, ASLEEP, LOADING, READY, BROKEN }

    /**
     * What config.yml says (chat.microphone).
     *
     * @param most   so many players at once are understood
     * @param memory so many MB have to be free (0 = don't check)
     */
    record Settings(boolean on, int most, int memory) {}

    /** The ears get the sound in pieces of a tenth of a second. */
    private static final int PIECE = RATE / 10;
    private static final short[] NOTHING = new short[PIECE];
    /** Within this time the name has to be said. If it isn't, the rest of the sentence isn't listened to. */
    private static final int NAME_WITHIN = RATE * 5 / 2;
    /** Nobody says anything longer than this to a power (15 seconds). */
    private static final int LONGEST = RATE * 15;
    /** So long somebody has to be quiet until a new sentence begins, if their microphone is always on... */
    private static final int PAUSE = RATE * 4 / 10;
    /** ...and if it is never quiet there: after this time it listens to them again anyway. */
    private static final int DEAF = RATE * 8;
    /** Quieter than this is only noise (of 32,768). */
    private static final int QUIET = 260;
    /** No packet for this long: they have stopped, and the packet that says so got lost. */
    private static final long GONE = TimeUnit.MILLISECONDS.toNanos(700);
    /** They only said its name: so long it waits for what they want. */
    private static final long CALLED = 6_000;
    /** A word is only understood a moment after it was said. */
    private static final long LATE = TimeUnit.MILLISECONDS.toNanos(1500);
    /** So many packets (15 seconds) may wait. If the computer is too slow for more, some of them are lost. */
    private static final int WAITING = 750;
    /** After so many packets it is the next player's turn. */
    private static final int TURN = 25;
    /** Two packets that never come from a player: they stopped talking, and they are gone. */
    private static final byte[] END = new byte[0];
    private static final byte[] CLOSE = new byte[0];

    private final Logger log;
    private final Calls calls;
    private final Library library;
    private final Consumer<Said> heard;

    /** Who is listened to, and the name of their power in small letters. */
    private volatile Map<UUID, String> names = Map.of();
    /** Until when (System.nanoTime) each player can talk to their power without saying its name. */
    private final Map<UUID, Long> until = new ConcurrentHashMap<>();
    private final Map<UUID, Voice> voices = new ConcurrentHashMap<>();

    private volatile Settings settings = new Settings(false, 4, 400);
    private volatile Link link;
    /** Somebody with a microphone was here: only then is the memory for it needed. */
    private volatile boolean needed;
    private volatile boolean stopped;

    /** Loads and unloads the ears, one thing after another. */
    private final ExecutorService loader = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "MythicPowers-speech");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean queued = new AtomicBoolean();
    /** The thread of the loader while it downloads something. */
    private volatile Thread downloading;
    private volatile Engine engine;
    private volatile State state = State.OFF;
    private volatile String reason = "";
    /** When it broke, and whether it may work if it is simply tried again. */
    private volatile long brokenAt;
    private volatile boolean again;
    private volatile int percent;
    private volatile long movedAt;
    private volatile long complainedAt = System.nanoTime() - TimeUnit.HOURS.toNanos(1);

    /** @param heard is told what was said, on one of the threads of this class */
    Hearing(Logger log, Calls calls, Library library, Consumer<Said> heard) {
        this.log = log;
        this.calls = calls;
        this.library = library;
        this.heard = heard;
    }

    // ------------------------------------------------------------------ what the rest of the plugin asks and tells

    /** The voice chat is there. */
    void link(Link link) {
        this.link = link;
        check(false);
    }

    boolean linked() {
        return link != null;
    }

    /** The settings may have changed (this is called a lot: only what is really different does something). */
    void settings(Settings settings) {
        this.settings = settings;
        check(true);
    }

    /** Who is listened to from now on: the players and the names of their powers in small letters. Once a second. */
    void names(Map<UUID, String> names) {
        this.names = Map.copyOf(names);
        Link chat = link;
        if (chat != null && !needed) {
            for (UUID id : names.keySet()) if (chat.mic(id) == Mic.ON) needed = true;
        }
        // a download that has stood still for two minutes will never end
        Thread download = downloading;
        if (download != null && System.nanoTime() - movedAt > TimeUnit.MINUTES.toNanos(2)) download.interrupt();
        check(false);
    }

    State state() {
        return state;
    }

    /** Why it is broken. */
    String reason() {
        return reason;
    }

    /** How much of the files is downloaded. */
    int percent() {
        return percent;
    }

    /** True if powers can hear on this server, now or in a moment. */
    boolean possible() {
        return settings.on() && link != null && state != State.BROKEN;
    }

    /** What microphone a player has. */
    Mic mic(UUID player) {
        Link chat = link;
        return chat == null ? Mic.NONE : chat.mic(player);
    }

    /** How many blocks away others hear what a player says. */
    double distance() {
        Link chat = link;
        return chat == null ? 0 : chat.distance();
    }

    /** True while a player is saying something. */
    boolean talking(UUID player) {
        Voice voice = voices.get(player);
        return voice != null && voice.talking;
    }

    /** For so many milliseconds a player can talk to their power without its name. */
    void open(UUID player, long millis) {
        until.merge(player, System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis), (a, b) -> b - a > 0 ? b : a);
    }

    /** From now on it needs its name again. */
    void close(UUID player) {
        until.remove(player);
    }

    private boolean isOpen(UUID player, long late) {
        Long end = until.get(player);
        return end != null && end + late - System.nanoTime() > 0;
    }

    /** A player left. */
    void gone(UUID player) {
        until.remove(player);
        Voice voice = voices.remove(player);
        if (voice != null) voice.add(CLOSE);
    }

    /** The plugin is switched off: everything ends, and all memory is given back. */
    void stop() {
        stopped = true;
        loader.shutdownNow();
        try {
            // (if it is loading right now, it closes everything itself as soon as it is done)
            if (loader.awaitTermination(4, TimeUnit.SECONDS)) unload();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ loading and unloading

    private boolean wanted() {
        return !stopped && settings.on() && link != null;
    }

    /** Has something changed, so that the ears have to be loaded or unloaded? */
    private void check(boolean retry) {
        if (stopped) return;
        long broken = System.nanoTime() - brokenAt;
        boolean todo = !wanted() ? state != State.OFF : switch (state) {
            case OFF -> true;
            case ASLEEP -> needed;
            // (at once if an admin changed something, else now and then if it was only the internet)
            case BROKEN -> retry && broken > TimeUnit.SECONDS.toNanos(30) || again && broken > TimeUnit.MINUTES.toNanos(10);
            default -> false;
        };
        if (!todo || !queued.compareAndSet(false, true)) return;
        try {
            loader.execute(this::load);
        } catch (RejectedExecutionException ex) {
            queued.set(false);
        }
    }

    /** Makes everything the way it should be right now. Only on the loader's thread. */
    private void load() {
        queued.set(false);
        try {
            if (!wanted()) {
                unload();
                state = State.OFF;
                return;
            }
            if (engine != null) {
                state = State.READY;
                return;
            }
            String no = library.unsupported();
            if (no != null) {
                broken(no, false);
                return;
            }
            if (!library.ready()) {
                percent = 0;
                movedAt = System.nanoTime();
                state = State.DOWNLOADING;
                log.info("The powers are learning to hear: downloading a speech program and the English language for it (67 MB, only once).");
                downloading = Thread.currentThread();
                try {
                    library.prepare(done -> {
                        percent = done;
                        movedAt = System.nanoTime();
                    });
                } catch (IOException ex) {
                    if (!stopped) broken("the download didn't work: " + message(ex) + ". " + library.byHand(), true);
                    return;
                } finally {
                    downloading = null;
                }
                log.info("The download is done.");
            }
            if (!wanted() || !needed) {
                state = wanted() ? State.ASLEEP : State.OFF;
                return;
            }
            state = State.LOADING;
            long free = Memory.free();
            int need = settings.memory();
            if (need > 0 && free >= 0 && free < need) {
                broken("only " + free + " MB of memory are free, and understanding speech needs about 300. The server doesn't risk it with less than "
                        + need + " (chat.microphone.free-memory-mb in config.yml). Give Java a little less (-Xmx), so that something is left", true);
                return;
            }
            if (need > 0 && free >= 0 && free - Memory.promised() < need) {
                log.warning("The memory could get tight: " + free + " MB are free, but Java itself may still take " + Memory.promised()
                        + " of them, and understanding speech needs about 300. If this server ever stops without an error, give Java a little less (-Xmx).");
            }
            Ears ears = library.open();
            if (!wanted()) {
                ears.close();
                state = State.OFF;
                return;
            }
            engine = new Engine(ears);
            state = State.READY;
            log.info("The powers can hear now: players with the mod Simple Voice Chat can talk to theirs with their voice.");
        } catch (InterruptedException ex) {
            if (!stopped) broken("the download stood still. " + library.byHand(), true);
        } catch (Throwable ex) {
            if (!stopped) broken("the speech program doesn't run on this computer: " + message(ex), false);
        }
    }

    private void broken(String why, boolean again) {
        reason = why;
        this.again = again;
        brokenAt = System.nanoTime();
        state = State.BROKEN;
        log.warning("The powers can't hear (writing to them works): " + why + ".");
    }

    static String message(Throwable ex) {
        String text = ex.getMessage();
        return text == null || text.isBlank() ? ex.getClass().getSimpleName() : text.lines().findFirst().orElse("").trim();
    }

    /** Only while nothing else loads or unloads: on the loader's thread, or when that is done. */
    private void unload() {
        Engine old = engine;
        if (old == null) return;
        engine = null;
        old.workers.shutdownNow();
        try {
            if (!old.workers.awaitTermination(3, TimeUnit.SECONDS)) {
                // taking the memory away from a program that is still running would crash the server: better to leave it
                log.warning("The speech program is still busy, so its memory stays in use until the server restarts.");
                return;
            }
            for (Voice voice : voices.values()) {
                if (voice.engine == old && voices.remove(voice.id, voice) && voice.unpacker != null) voice.unpacker.close();
            }
            old.ears.close();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.log(Level.WARNING, "The speech program didn't close properly.", ex);
        }
    }

    /** The ears, and the threads that use them. */
    private final class Engine {
        private final Ears ears;
        private final ScheduledThreadPoolExecutor workers;
        private final Deque<Ear> free = new ArrayDeque<>();
        /** So many players are listened to right now. */
        private int taken;

        Engine(Ears ears) {
            this.ears = ears;
            // (a third of the computer at most: the rest belongs to the game)
            int threads = Math.max(1, Math.min(3, Runtime.getRuntime().availableProcessors() / 3));
            workers = new ScheduledThreadPoolExecutor(threads, task -> {
                // (more stack than usual: Vosk's own code runs on it too)
                Thread thread = new Thread(null, task, "MythicPowers-hearing", 4L << 20);
                thread.setDaemon(true);
                thread.setPriority(Thread.MIN_PRIORITY);
                return thread;
            });
            workers.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
            workers.scheduleWithFixedDelay(Hearing.this::quiet, 200, 200, TimeUnit.MILLISECONDS);
        }

        /** An ear for one more player, or null if too many are talking. One is kept for those who are in a conversation. */
        synchronized Ear take(boolean conversation) throws Exception {
            int most = Math.max(1, settings.most());
            if (taken >= most || !conversation && most > 1 && taken >= most - 1) return null;
            Ear ear = free.isEmpty() ? ears.ear() : free.pop();
            taken++;
            return ear;
        }

        /** @param ear null if it is broken: then nobody uses it anymore */
        synchronized void give(Ear ear) {
            taken--;
            if (ear != null) free.push(ear);
        }
    }

    // ------------------------------------------------------------------ listening

    /**
     * A packet from a player's microphone (an empty one: they stopped talking). This is called on the voice chat's own thread,
     * for everybody who is talking, 50 times a second: it only puts the packet aside.
     */
    void hear(UUID player, byte[] packet, boolean group) {
        Engine now = engine;
        if (now == null || !names.containsKey(player)) return;
        Voice voice = voices.get(player);
        if (voice == null || voice.engine != now) {
            if (packet.length == 0) return;
            voice = new Voice(player, now);
            voices.put(player, voice);
        }
        voice.last = System.nanoTime();
        voice.group = group;
        voice.talking = packet.length > 0;
        if (packet.length == 0) voice.add(END);
        else if (voice.waiting.get() < WAITING) voice.add(packet);
    }

    /** Five times a second: whose voice has stopped without saying so? And who hasn't said anything for a long time? */
    private void quiet() {
        try {
            long now = System.nanoTime();
            for (Voice voice : voices.values()) {
                if (voice.talking && now - voice.last > GONE) {
                    voice.talking = false;
                    voice.add(END);
                } else if (!voice.talking && now - voice.last > TimeUnit.MINUTES.toNanos(5) && voices.remove(voice.id, voice)) {
                    voice.add(CLOSE);
                }
            }
        } catch (RuntimeException ex) {
            complain(ex);
        }
    }

    private void complain(Throwable ex) {
        long now = System.nanoTime();
        if (now - complainedAt < TimeUnit.MINUTES.toNanos(10)) return;
        complainedAt = now;
        log.log(Level.WARNING, "A power couldn't understand somebody.", ex);
    }

    /** One player's voice. Any thread may add packets, but only one at a time works on them. */
    private final class Voice implements Runnable {
        private final UUID id;
        private final Engine engine;
        private final Queue<byte[]> packets = new ConcurrentLinkedQueue<>();
        private final AtomicInteger waiting = new AtomicInteger();
        private final AtomicBoolean busy = new AtomicBoolean();
        private volatile boolean talking;
        private volatile long last = System.nanoTime();
        private volatile boolean group;

        // everything from here on belongs to the thread that works on it
        private Unpacker unpacker;
        private Ear ear;
        /** They are talking (until END). */
        private boolean on;
        /** The next piece for the ear, and how much of it is there. */
        private final short[] piece = new short[PIECE];
        private int filled;
        /** The sentence: they were in a conversation when it began, its first word was said, its name was in it, how long it is. */
        private boolean inside;
        private boolean begun;
        private boolean called;
        private int length;
        /** Nothing of this is for the power. How long already, and how long it has been quiet. */
        private boolean deaf;
        private int ignored;
        private int pause;

        Voice(UUID id, Engine engine) {
            this.id = id;
            this.engine = engine;
        }

        void add(byte[] packet) {
            packets.add(packet);
            waiting.incrementAndGet();
            wake();
        }

        private void wake() {
            if (!busy.compareAndSet(false, true)) return;
            try {
                engine.workers.execute(this);
            } catch (RejectedExecutionException ex) {
                busy.set(false);
            }
        }

        @Override
        public void run() {
            try {
                for (int i = 0; i < TURN; i++) {
                    byte[] packet = packets.poll();
                    if (packet == null) break;
                    waiting.decrementAndGet();
                    if (packet == CLOSE) {
                        end();
                        if (unpacker != null) unpacker.close();
                        unpacker = null;
                    } else if (packet == END) {
                        end();
                    } else {
                        next(packet);
                    }
                }
            } catch (Throwable ex) {
                // this ear may be broken: the next sentence gets another one
                if (ear != null) engine.give(null);
                ear = null;
                deaf = true;
                ignored = 0;
                pause = 0;
                complain(ex);
            } finally {
                busy.set(false);
                if (!packets.isEmpty()) wake();
            }
        }

        /** The next 20 milliseconds. */
        private void next(byte[] packet) throws Exception {
            if (unpacker == null) unpacker = link.unpacker();
            short[] sound;
            try {
                sound = unpacker.unpack(packet);
            } catch (RuntimeException ex) {
                // a broken packet: go on with the next one
                unpacker.reset();
                return;
            }
            if (!on) {
                on = true;
                begin(true);
            }
            if (deaf) {
                ignored += sound.length;
                if (!loud(sound)) {
                    pause += sound.length;
                    keep(sound);
                    return;
                }
                boolean fresh = pause >= PAUSE;
                pause = 0;
                if (!fresh) filled = 0;
                if (!fresh && ignored < DEAF) return;
                begin(fresh);
            }
            for (int at = 0; at < sound.length && !deaf; ) {
                if (filled == PIECE) {
                    listen();
                    continue;
                }
                int some = Math.min(PIECE - filled, sound.length - at);
                System.arraycopy(sound, at, piece, filled, some);
                at += some;
                filled += some;
            }
        }

        /** The last tenth of a second before they go on: a word begins more quietly than it goes on, and "Void" needs its V. */
        private void keep(short[] sound) {
            int some = Math.min(sound.length, PIECE);
            int old = Math.min(filled, PIECE - some);
            System.arraycopy(piece, filled - old, piece, 0, old);
            System.arraycopy(sound, sound.length - some, piece, old, some);
            filled = old + some;
        }

        /** @param now they are talking already. If not, the sentence begins with the first word that is understood */
        private void begin(boolean now) throws Exception {
            begun = now;
            inside = isOpen(id, 0);
            called = false;
            length = 0;
            deaf = false;
            if (ear == null) ear = engine.take(inside);
            if (ear == null) ignore();
        }

        private void listen() throws Exception {
            filled = 0;
            length += PIECE;
            if (ear.accept(piece, PIECE)) {
                understood(ear.sentence());
                begin(false);
                return;
            }
            if (!begun) {
                if (length % (PIECE * 3) == 0 && !ear.partial().isEmpty()) {
                    begun = true;
                    inside = isOpen(id, LATE);
                    length = 0;
                } else if (length >= NAME_WITHIN * 2) {
                    // a microphone that is always on, and nobody says anything
                    ignore();
                }
            } else if (length >= LONGEST) {
                understood(ear.rest());
                ignore();
            } else if (!inside && !called && length >= NAME_WITHIN) {
                String name = names.get(id);
                String partial = ear.partial();
                if (name != null && calls.spoken(partial, name) != null) called = true;
                else if (name == null || !partial.isEmpty() || length >= NAME_WITHIN * 2) ignore();
            }
        }

        /** The rest of what they say isn't for their power, or too many others are talking. Until the next pause. */
        private void ignore() {
            release();
            deaf = true;
            ignored = 0;
            pause = 0;
        }

        /** They stopped talking. */
        private void end() throws Exception {
            if (!on) return;
            on = false;
            if (ear != null) {
                understood(filled > 0 && ear.accept(piece, filled) ? ear.sentence() : ear.rest());
                release();
            }
            deaf = false;
            filled = 0;
            if (unpacker != null) unpacker.reset();
        }

        /** Gives the ear back, for the next player. */
        private void release() {
            filled = 0;
            Ear mine = ear;
            if (mine == null) return;
            ear = null;
            try {
                // (it gets used to a voice while it listens, and only forgets that at the end of a sentence with something in it)
                mine.accept(NOTHING, PIECE);
                mine.rest();
                engine.give(mine);
            } catch (Exception ex) {
                engine.give(null);
                complain(ex);
            }
        }

        private void understood(String text) {
            String name = names.get(id);
            if (text.isBlank() || name == null) return;
            if (!inside) {
                Calls.Call call = calls.spoken(text, name);
                if (call == null) return;
                // "Void..." and then a pause: what comes now is what they want from it
                if (call.sure() && call.rest().isEmpty()) open(id, CALLED);
            }
            heard.accept(new Said(id, text, inside, group));
        }
    }

    /** True if somebody is speaking in this piece of sound, false for silence and a little noise. */
    private static boolean loud(short[] sound) {
        long sum = 0;
        for (short one : sound) sum += (long) one * one;
        return sound.length > 0 && sum / sound.length > (long) QUIET * QUIET;
    }
}
