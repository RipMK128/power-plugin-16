package com.mythicpowers.chat;

import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.events.*;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.packets.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;
import java.util.logging.*;

/** Simple Voice Chat's side, played by hand: scripted words go in as packets, what the powers hear comes out. */
public final class PipelineTest {
    static int ok, bad;
    static void check(String what, boolean good) { if (good) ok++; else { bad++; System.out.println("  FAIL  " + what); } }
    static final List<String> VOCAB = new ArrayList<>();
    static final AtomicInteger decoders = new AtomicInteger(), closed = new AtomicInteger(), listened = new AtomicInteger(), ears = new AtomicInteger();
    static volatile boolean earFails;

    static final class Decoder implements OpusDecoder {
        boolean closed;
        public short[] decode(byte[] d) {
            if (d.length == 1 && d[0] == 'X') throw new RuntimeException("broken packet");
            short[] s = new short[960]; String word = new String(d, StandardCharsets.UTF_8);
            if (word.equals("~")) return s;                       // silence
            Arrays.fill(s, (short)5000);
            if (!word.equals("-")) synchronized (VOCAB) { int i = VOCAB.indexOf(word); if (i < 0) { i = VOCAB.size(); VOCAB.add(word); } s[0] = (short)(20000 + i); }
            return s;
        }
        public short[][] decode(byte[] d, int n) { return null; }
        public void resetState() { } public boolean isClosed() { return closed; }
        public void close() { if (!closed) { closed = true; PipelineTest.closed.incrementAndGet(); } }
    }
    static final class Ear implements Hearing.Ear {
        private final List<String> words = new ArrayList<>(); private String done = "";
        public boolean accept(short[] s, int n) {
            if (earFails) throw new IllegalStateException("the speech program broke");
            listened.incrementAndGet(); boolean silent = true;
            for (int i = 0; i < n; i++) { if (s[i] >= 20000) synchronized (VOCAB) { words.add(VOCAB.get(s[i] - 20000)); } if (s[i] != 0) silent = false; }
            if (silent && !words.isEmpty()) { done = String.join(" ", words); words.clear(); return true; }
            return false;
        }
        public String sentence() { return done; } public String partial() { return String.join(" ", words); }
        public String rest() { String r = String.join(" ", words); words.clear(); return r; }
    }
    static final class Library implements Hearing.Library {
        boolean there = true, failDownload; int opened, shut;
        public String unsupported() { return null; } public boolean ready() { return there; }
        public void prepare(IntConsumer p) throws java.io.IOException { p.accept(50); if (failDownload) throw new java.io.IOException("no internet"); there = true; p.accept(100); }
        public Hearing.Ears open() { opened++; return new Hearing.Ears() { public Hearing.Ear ear() { ears.incrementAndGet(); return new Ear(); } public void close() { shut++; } }; }
        public String byHand() { return "By hand."; }
    }
    static final class Who { final UUID id = UUID.randomUUID(); boolean installed = true, connected = true, muted, disabled, group; }
    static final Map<UUID, Who> online = new ConcurrentHashMap<>();
    static VoicechatConnection connection(Who w) {
        return w == null ? null : new VoicechatConnection() {
            public boolean isInGroup() { return w.group; } public boolean isConnected() { return w.connected; } public boolean isMuted() { return w.muted; }
            public boolean isDisabled() { return w.disabled; } public boolean isInstalled() { return w.installed; } public ServerPlayer getPlayer() { return () -> w.id; } };
    }
    static final VoicechatServerApi API = new VoicechatServerApi() {
        public VoicechatConnection getConnectionOf(UUID id) { return connection(online.get(id)); }
        public OpusDecoder createDecoder() { decoders.incrementAndGet(); return new Decoder(); }
        public double getVoiceChatDistance() { return 48.0; } };
    static Consumer<MicrophonePacketEvent> listener; static int priority;
    static void packet(Who w, String word) {
        byte[] d = word == null ? new byte[0] : word.getBytes(StandardCharsets.UTF_8);
        listener.accept(new MicrophonePacketEvent() {
            public MicrophonePacket getPacket() { return () -> d; } public VoicechatConnection getSenderConnection() { return connection(w); }
            public VoicechatConnection getReceiverConnection() { return null; } public VoicechatServerApi getVoicechat() { return API; } public boolean isCancelled() { return false; } });
    }
    /** Says the words (200 ms each, but sent at once) and lets go of the talk key. */
    static void say(Who w, String words, boolean letGo) { for (String x : words.split(" ")) { packet(w, x); for (int i = 0; i < 9; i++) packet(w, "-"); } if (letGo) packet(w, null); }
    static final BlockingQueue<Hearing.Said> heard = new LinkedBlockingQueue<>();
    static Hearing.Said next() throws Exception { return heard.poll(1500, TimeUnit.MILLISECONDS); }
    static Hearing.Said none() throws Exception { return heard.poll(450, TimeUnit.MILLISECONDS); }
    static boolean state(Hearing h, Hearing.State s) throws Exception { for (int i = 0; i < 300 && h.state() != s; i++) Thread.sleep(10); return h.state() == s; }

    public static void main(String[] a) throws Exception {
        Lines lines = new Lines();
        for (String f : List.of("words", "facts", "first-words", "common", "rare", "epic", "legendary", "mythic", "voidborn")) check("reads " + f, lines.read(Files.readString(Path.of(a[0], f + ".js"))));
        List<String> logged = new CopyOnWriteArrayList<>(); Logger log = Logger.getAnonymousLogger(); log.setUseParentHandlers(false);
        log.addHandler(new Handler() { public void publish(LogRecord r) { logged.add(r.getLevel() + " " + r.getMessage()); } public void flush() { } public void close() { } });
        Library lib = new Library(); Hearing h = new Hearing(log, new Calls(lines), lib, heard::add);
        VoiceHook link = new VoiceHook(PipelineTest.class.getClassLoader(), h, log); VoicechatPlugin addon = (VoicechatPlugin)link.addon();
        check("add-on has its own id", addon.getPluginId().equals("mythicpowers")); check("add-on equals itself", addon.equals(addon) && addon.hashCode() == addon.hashCode() && !addon.equals(link));
        h.settings(new Hearing.Settings(true, 4, 0)); check("nothing before Simple Voice Chat asks", !h.linked() && h.state() == Hearing.State.OFF);
        addon.initialize(API); addon.registerEvents(new EventRegistration() { @SuppressWarnings("unchecked") public <T extends Event> void registerEvent(Class<T> t, Consumer<T> c, int p) { check("asks for microphone packets only", t == MicrophonePacketEvent.class); listener = (Consumer<MicrophonePacketEvent>)c; priority = p; } });
        check("linked", h.linked() && h.possible()); check("lets other add-ons mute first", priority < 0); check("sleeps while nobody has a microphone", state(h, Hearing.State.ASLEEP) && lib.opened == 0);

        Who p = new Who(); online.put(p.id, p);
        check("ready to talk", link.mic(p.id) == Hearing.Mic.ON); p.muted = true; check("muted", link.mic(p.id) == Hearing.Mic.OFF); p.muted = false; p.disabled = true; check("voice chat off", link.mic(p.id) == Hearing.Mic.OFF); p.disabled = false;
        p.connected = false; check("not connected", link.mic(p.id) == Hearing.Mic.OFF); p.connected = true; p.installed = false; check("no mod", link.mic(p.id) == Hearing.Mic.NONE); check("nobody", link.mic(UUID.randomUUID()) == Hearing.Mic.NONE);
        h.names(Map.of(p.id, "ember")); check("no mod: the program isn't started", h.state() == Hearing.State.ASLEEP && lib.opened == 0); p.installed = true; check("distance", link.distance() == 48.0);
        h.names(Map.of(p.id, "ember")); check("wakes up for a microphone", state(h, Hearing.State.READY) && lib.opened == 1);

        say(p, "ember tell me a joke", true); Hearing.Said s = next(); check("name and request", s != null && s.text().equals("ember tell me a joke") && !s.open() && !s.group() && s.player().equals(p.id));
        say(p, "hello my friend", true); check("not for the power", none() == null);
        p.group = true; say(p, "ember tell me a story", true); s = next(); check("in a voice group", s != null && s.group()); p.group = false;
        h.open(p.id, 900); say(p, "what about you", true); s = next(); check("conversation: no name needed", s != null && s.open() && s.text().equals("what about you"));
        Thread.sleep(1000); say(p, "what about you", true); check("conversation is over", none() == null);
        h.open(p.id, 5000); h.close(p.id); say(p, "what about you", true); check("conversation closed", none() == null);
        say(p, "ember", true); s = next(); check("only the name", s != null && s.text().equals("ember")); say(p, "how are you", true); s = next(); check("...opens a conversation", s != null && s.open()); h.close(p.id);
        say(p, "ember good morning", false); s = next(); check("connection lost while talking: heard after a moment", s != null && s.text().equals("ember good morning"));
        say(p, "ember tell me a joke", false); for (int i = 0; i < 10; i++) packet(p, "~"); s = next(); check("a pause ends a sentence", s != null && s.text().equals("ember tell me a joke")); packet(p, null);
        packet(p, "X"); say(p, "ember hello", true); s = next(); check("a broken packet is skipped", s != null && s.text().equals("ember hello"));

        int before = listened.get(); say(p, "one two three four five six seven eight nine ten one two three four five six seven eight nine ten one two three four five six seven eight nine ten", true); Thread.sleep(500);
        check("stops listening to a talk without its name (" + (listened.get() - before) + " of 60 pieces)", listened.get() - before <= 27 && heard.isEmpty());
        say(p, "ember hello", true); s = next(); check("...and listens again afterwards", s != null);
        Who stranger = new Who(); online.put(stranger.id, stranger); int d = decoders.get(); say(stranger, "ember hello", true); check("a player who isn't listened to isn't even unpacked", none() == null && decoders.get() == d);

        Map<UUID, String> many = new HashMap<>(Map.of(p.id, "ember")); List<Who> crowd = new ArrayList<>();
        for (int i = 0; i < 8; i++) { Who w = new Who(); online.put(w.id, w); crowd.add(w); many.put(w.id, "ember"); } h.names(many); int used = ears.get();
        for (Who w : crowd) say(w, "ember tell me a joke", false); Thread.sleep(300); check("never listens to more than 4 at once (" + ears.get() + ")", ears.get() <= 4);
        h.open(p.id, 4000); say(p, "are you there", true); s = null; for (int i = 0; i < 12; i++) { Hearing.Said x = heard.poll(300, TimeUnit.MILLISECONDS); if (x != null && x.player().equals(p.id)) s = x; } check("a conversation still gets through in a crowd", s != null && s.open());
        for (Who w : crowd) { packet(w, null); h.gone(w.id); } Thread.sleep(300); heard.clear(); check("unpackers of players who left are closed", closed.get() >= 8);

        earFails = true; say(p, "ember hello", true); Thread.sleep(300); earFails = false; check("a failing speech program is logged once", logged.stream().filter(x -> x.contains("couldn't understand")).count() == 1);
        for (int i = 0; i < 30; i++) packet(p, "~"); packet(p, null); say(p, "ember hello", true); s = next(); check("...and the next sentence works", s != null);

        h.settings(new Hearing.Settings(false, 4, 0)); check("turned off: memory is given back", state(h, Hearing.State.OFF) && lib.shut == 1); say(p, "ember hello", true); check("turned off: deaf", none() == null && !h.possible());
        h.settings(new Hearing.Settings(true, 4, 0)); h.names(Map.of(p.id, "ember")); check("turned on again", state(h, Hearing.State.READY)); say(p, "ember hello", true); check("...and hears", next() != null);
        h.stop(); check("stopped", lib.shut == 2); h.stop();

        Library offline = new Library(); offline.there = false; offline.failDownload = true; Hearing b = new Hearing(log, new Calls(lines), offline, heard::add); b.settings(new Hearing.Settings(true, 4, 0)); b.link(link);
        check("no internet: says why", state(b, Hearing.State.BROKEN) && b.reason().contains("no internet") && !b.possible()); b.stop();
        Library fresh = new Library(); fresh.there = false; Hearing c = new Hearing(log, new Calls(lines), fresh, heard::add); c.settings(new Hearing.Settings(true, 4, 0)); c.link(link); check("downloads the first time, then sleeps", state(c, Hearing.State.ASLEEP) && c.percent() == 100); c.stop();
        String os = System.getProperty("os.name"); if (os.contains("Mac")) check("a Mac never looks full", Memory.free() == -1L); System.setProperty("os.name", "Linux"); check("elsewhere it is known", Memory.free() >= 0L);
        Hearing m = new Hearing(log, new Calls(lines), new Library(), heard::add); m.settings(new Hearing.Settings(true, 4, 100_000_000)); m.link(link); m.names(Map.of(p.id, "ember")); check("too little memory: isn't started", state(m, Hearing.State.BROKEN) && m.reason().contains("chat.microphone.free-memory-mb")); m.stop();
        System.out.println("pipeline: " + ok + " passed, " + bad + " failed"); System.exit(bad == 0 ? 0 : 1);
    }
}
