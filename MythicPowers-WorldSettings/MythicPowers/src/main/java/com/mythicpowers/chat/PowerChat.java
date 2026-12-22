package com.mythicpowers.chat;

import com.mythicpowers.MythicPowers;
import com.mythicpowers.fx.Sounds;
import com.mythicpowers.power.AbilitySpec;
import com.mythicpowers.power.Heads;
import com.mythicpowers.power.Power;
import com.mythicpowers.power.PowerManager;
import com.mythicpowers.stats.Stats;
import com.mythicpowers.util.Clients;
import com.mythicpowers.util.Keys;
import com.mythicpowers.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;

/**
 * Talking to your power (2.3.0): /chat ember how are you? Every power has a character of its own, and the rarer it is, the
 * prouder it is: a Common one is glad about every word, a VoidBorn one looks down on everybody. And it speaks first: a
 * player who gets a new power hears what it thinks of that (meet, Speech).
 * <p>
 * It is no AI and needs no internet: what the powers say and understand is in the text files in src/main/resources/chat
 * (Lines), Brain finds out what a message is about, Talk picks the answer, and this class does everything that has to do
 * with the game: the command, the facts (kills, cooldowns, keys...), and how the answer looks and sounds. Only the player
 * who wrote sees it.
 * <p>
 * Players with the mod Simple Voice Chat can also talk to their power out loud (2.5.0). VoiceHook brings their voice, Hearing
 * turns it into words, and Meant decides whether they were for the power. From there on it is the same as with /chat.
 */
public final class PowerChat implements CommandExecutor, TabCompleter, Listener {

    private static final String ADMIN = "mythicpowers.admin";
    private static final List<String> FILES = List.of("words", "facts", "first-words", "common", "rare", "epic", "legendary", "mythic",
            "voidborn");
    /** What Tab offers, and what /chat alone shows as things to try. */
    private static final List<String> STARTERS = List.of("hello", "joke", "story", "secret", "abilities", "kills", "fight", "help");
    /** The voice of each rarity, from Common to VoidBorn: the prouder, the deeper. */
    private static final float[] VOICE = {1.0f, 0.94f, 0.87f, 0.79f, 0.71f, 0.6f};
    /** The first words wait this many ticks: until the big title with the power's name is gone (Reveal). */
    private static final int TITLE = 84;
    /** So many letters fit next to each other on the screen, even in a small window. */
    private static final int WIDTH = 38;
    /** Where players get the mod that lets a power hear them. */
    private static final String MOD_PAGE = "https://modrinth.com/plugin/simple-voice-chat";
    private static final List<String> SWITCH = List.of("on", "off");
    /** After one of these the conversation is over, and the power needs its name again. */
    private static final Set<String> GOODBYES = Set.of("bye", "night", "brb", "quiet");
    /** Milliseconds a player needs to read one letter of an answer. */
    private static final long READING = 45;
    /** Ticks between "I can hear you!" and the answer to what was said. */
    private static final long AFTER_VOICE = 50;

    private final MythicPowers plugin;
    private final Lines lines = new Lines();
    /** Null if the text files are missing in the jar: then nobody can talk. */
    private final Brain brain;
    /** Every power's name in small letters: how it is written, and its rarity in small letters. */
    private final Map<String, String> names = new HashMap<>();
    private final Map<String, String> rarities = new HashMap<>();
    /** The conversations since the player joined. Nothing of them is saved. */
    private final Map<UUID, Map<Power, Talk>> talks = new HashMap<>();
    /** When each player wrote their last message. */
    private final Map<UUID, Long> wrote = new HashMap<>();
    /** The power each player lost last: the new one has something to say about it. */
    private final Map<UUID, Power> had = new HashMap<>();
    /** The first words each player has heard since they joined, and the ones that are being said right now. */
    private final Map<UUID, Set<String>> heard = new HashMap<>();
    private final Map<UUID, Speech> speeches = new HashMap<>();
    /** The powers' ears (2.5.0). Null without their words: then there is nothing to listen for. */
    private final Calls calls;
    private final Hearing hearing;
    /** Whether a player lets their power listen, and whether they were told that it does. */
    private final NamespacedKey micKey;
    private final NamespacedKey toldKey;
    private BukkitTask listening;
    /** Who may call their power by its name in the normal chat (chat.by-name). The chat asks from another thread. */
    private volatile Map<UUID, String> byName = Map.of();

    public PowerChat(MythicPowers plugin) {
        this.plugin = plugin;
        for (Power power : Power.values()) {
            names.put(id(power), power.displayName());
            rarities.put(id(power), power.rarity().label().toLowerCase(Locale.ROOT));
        }
        List<String> missing = new ArrayList<>();
        for (String file : FILES) {
            if (!read("chat/" + file + ".js")) missing.add(file + ".js");
        }
        brain = missing.isEmpty() ? new Brain(lines, names.keySet()) : null;
        micKey = new NamespacedKey(plugin, "mic");
        toldKey = new NamespacedKey(plugin, "mic-told");
        calls = new Calls(lines);
        hearing = brain == null ? null
                : new Hearing(plugin.getLogger(), calls, new SpeechFiles(plugin.getDataFolder().toPath().resolve("speech")), this::said);
        if (brain == null) {
            plugin.getLogger().warning("Nobody can talk to their power (/chat): this jar has no chat/" + String.join(", chat/", missing)
                    + ". The folder src/main/resources/chat has to be on GitHub too when the jar is built.");
        }
    }

    private boolean read(String file) {
        try (InputStream in = plugin.getResource(file)) {
            return in != null && lines.read(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException ex) {
            return false;
        }
    }

    /** Its name in small letters: its section in the text files, and what players type after /chat. */
    private static String id(Power power) {
        return power.displayName().toLowerCase(Locale.ROOT);
    }

    /** Starts to listen, on a server with Simple Voice Chat (2.5.0). */
    public void start() {
        reload();
        if (hearing == null) return;
        VoiceHook.connect(hearing, plugin.getLogger());
        listening = Bukkit.getScheduler().runTaskTimer(plugin, this::listen, 20L, 20L);
    }

    /** The settings may have changed. */
    public void reload() {
        if (hearing == null) return;
        hearing.settings(new Hearing.Settings(on() && plugin.powers().pluginOn() && set("microphone.enabled", true),
                (int) Math.max(1, num("microphone.players-at-once", 4)), (int) num("microphone.free-memory-mb", 400)));
    }

    public void stop() {
        if (listening != null) listening.cancel();
        listening = null;
        if (hearing != null) hearing.stop();
    }

    // ------------------------------------------------------------------ settings

    private boolean set(String name, boolean def) {
        return plugin.getConfig().getBoolean("chat." + name, def);
    }

    private double num(String name, double def) {
        return Math.max(0, plugin.getConfig().getDouble("chat." + name, def));
    }

    /** True if players can talk to their power on this server (chat.enabled). */
    public boolean on() {
        return brain != null && set("enabled", true);
    }

    /** Admins may talk to every power, to get to know them; everyone else only to their own one (chat.only-own-power). */
    private boolean any(Player p) {
        return p.hasPermission(ADMIN) || !set("only-own-power", true);
    }

    /** "/chat", or "/power chat" if another plugin on this server took the short one. */
    private String typed() {
        PluginCommand command = Bukkit.getPluginCommand("chat");
        return command != null && command.getPlugin().equals(plugin) ? "/chat" : "/power chat";
    }

    // ------------------------------------------------------------------ the command

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        run(sender, args);
        return true;
    }

    /** /chat ... and /power chat ...: "ember how are you", or only "how are you" for the player's own power. */
    public void run(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.msg("Only a player can talk to a power.", NamedTextColor.RED));
            return;
        }
        if (aboutMic(args)) {
            mic(p, args.length == 1 ? null : args[1].equalsIgnoreCase("on"));
            return;
        }
        String no = problem(p);
        if (no != null) {
            p.sendMessage(Text.msg(no, NamedTextColor.RED));
            return;
        }
        Power own = plugin.powers().get(p);
        Power named = args.length == 0 ? null : named(args[0], own);
        Power power = named != null ? named : own;
        if (power == null || own == null && !any(p)) {
            p.sendMessage(Text.msg("You don't have a power yet! Use /power roll to spin.", NamedTextColor.RED));
            return;
        }
        if (args.length == 0) {
            help(p, power);
            return;
        }
        long now = System.currentTimeMillis();
        if (now - wrote.getOrDefault(p.getUniqueId(), 0L) < num("cooldown", 1.5) * 1000) {
            p.sendMessage(Text.msg("One thing at a time. Wait a moment.", NamedTextColor.GRAY));
            return;
        }
        wrote.put(p.getUniqueId(), now);

        tell(p, power, String.join(" ", named != null ? Arrays.copyOfRange(args, 1, args.length) : args).trim(), false);
    }

    /** Shows a player what they told their power, and lets it answer. */
    private void tell(Player p, Power power, String message, boolean spoken) {
        if (!message.isEmpty()) {
            p.sendMessage(Component.text(spoken ? "♪ You → " : "You → ", NamedTextColor.DARK_GRAY)
                    .append(Component.text(power.displayName(), power.theme().text()))
                    .append(Component.text(": " + message, NamedTextColor.GRAY)));
        }
        // it thinks for a moment before it answers
        long delay = Math.round(Math.min(10, num("answer-delay", 1.0)) * 20);
        Speech speech = speeches.get(p.getUniqueId());
        if (speech != null && speech.power == power) {
            if (!speech.begun && (message.isEmpty() || !speech.talk.serious(message, new Now(p, power, speech.talk)))) {
                // they are faster than their new power: its first words are the answer
                speech.left = (int) Math.max(1, delay);
                return;
            }
            // they interrupt its first words, or need a real answer: it answers instead of going on with them
            hush(p);
        }
        if (delay <= 0) answer(p, power, message, spoken);
        else Bukkit.getScheduler().runTaskLater(plugin, () -> answer(p, power, message, spoken), delay);
    }

    /** Why this player can't talk to a power right now, or null. */
    private String problem(Player p) {
        PowerManager pm = plugin.powers();
        if (brain == null) return "The powers can't talk on this server: their words are missing in the plugin (the console says more).";
        if (!pm.worldEnabled(p.getWorld())) return pm.offReason(p.getWorld());
        if (!on()) return "Talking to powers is turned off on this server.";
        if (!pm.canUse(p)) return "You don't have permission to use powers.";
        if (pm.isRolling(p)) return "Your roll isn't over yet. Your power will talk to you once it has found you.";
        return null;
    }

    /** The power this word names (a small typo in the player's own one is fine), or null. */
    private Power named(String word, Power own) {
        String w = Brain.bare(word);
        for (Power power : Power.values()) {
            if (w.equals(id(power)) || w.equals(power.id()) || w.equalsIgnoreCase(power.name())) return power;
        }
        return own != null && Brain.typo(w, id(own)) ? own : null;
    }

    /** /chat alone: how it works, with things to try. */
    private void help(Player p, Power power) {
        String start = typed() + " " + id(power) + " ";
        TextColor color = power.theme().text();
        p.sendMessage(Text.msg(Component.text("Talk to your power: ", NamedTextColor.GRAY)
                .append(Component.text(start + "<message>", color)
                        .clickEvent(ClickEvent.suggestCommand(start))
                        .hoverEvent(HoverEvent.showText(Component.text("Click to write to " + power.displayName(), NamedTextColor.YELLOW))))));
        TextComponent.Builder tries = Component.text().append(Component.text("  Try: ", NamedTextColor.DARK_GRAY));
        for (int i = 0; i < STARTERS.size(); i++) {
            String one = STARTERS.get(i);
            if (i > 0) tries.append(Component.text(" · ", NamedTextColor.DARK_GRAY));
            tries.append(Component.text(one, color)
                    .clickEvent(ClickEvent.runCommand("/power chat " + id(power) + " " + one))
                    .hoverEvent(HoverEvent.showText(Component.text(start + one, NamedTextColor.YELLOW))));
        }
        p.sendMessage(tries.build());
        p.sendMessage(Component.text("  Only you can see what the two of you say. The rarer a power, the prouder it is.", NamedTextColor.DARK_GRAY));
    }

    /** A line for the power's card (Reveal): your power can talk. Null while nobody can. */
    public Component hint(Power power) {
        if (!on()) return null;
        String start = typed() + " " + id(power) + " ";
        return Component.text("  ✎ Click here or type " + start + "hello to talk to your power", NamedTextColor.YELLOW)
                .clickEvent(ClickEvent.suggestCommand(start));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return complete(sender, args);
    }

    /** What Tab offers after /chat and /power chat: names of powers first, then things to say. */
    public List<String> complete(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p) || args.length == 0 || problem(p) != null) return List.of();
        Power own = plugin.powers().get(p);
        List<String> all = new ArrayList<>();
        if (args.length == 1) {
            if (own != null) all.add(id(own));
            if (hearing.linked()) all.add("mic");
            if (any(p)) {
                for (Power power : Power.values()) if (power != own) all.add(id(power));
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("mic")) {
            all.addAll(SWITCH);
        } else if (args.length == 2 && named(args[0], own) != null) {
            all.addAll(STARTERS);
        }
        String begun = args[args.length - 1].toLowerCase(Locale.ROOT);
        all.removeIf(word -> !word.startsWith(begun));
        return all;
    }

    /** A player left: the conversations are over. */
    public void forget(Player p) {
        hush(p);
        talks.remove(p.getUniqueId());
        wrote.remove(p.getUniqueId());
        had.remove(p.getUniqueId());
        heard.remove(p.getUniqueId());
        if (hearing != null) hearing.gone(p.getUniqueId());
    }

    // ------------------------------------------------------------------ out loud (2.5.0)

    /** Something a player said, as words. This is called on one of the threads of Hearing. */
    private void said(Hearing.Said said) {
        try {
            Bukkit.getScheduler().runTask(plugin, () -> spoken(said));
        } catch (IllegalPluginAccessException ex) {
            // the plugin is being switched off
        }
    }

    private void spoken(Hearing.Said said) {
        Player p = Bukkit.getPlayer(said.player());
        Power power = p == null ? null : plugin.powers().get(p);
        if (power == null || !micOn(p) || !told(p) || problem(p) != null) return;
        Talk talk = talk(p, power);
        String message = Meant.message(calls, said.text(), said.open(), said.group() || company(p), id(power), talk, new Now(p, power, talk));
        long now = System.currentTimeMillis();
        if (message == null || now - wrote.getOrDefault(p.getUniqueId(), 0L) < num("cooldown", 1.5) * 1000) return;
        wrote.put(p.getUniqueId(), now);
        tell(p, power, message, true);
    }

    /** Can another player hear this one? Then it isn't so clear who their words are for. */
    private boolean company(Player p) {
        double far = hearing.distance();
        for (Player other : p.getWorld().getPlayers()) {
            if (!other.equals(p) && p.canSee(other) && other.getLocation().distanceSquared(p.getLocation()) <= far * far
                    && hearing.mic(other.getUniqueId()) != Hearing.Mic.NONE) return true;
        }
        return false;
    }

    /** Once a second: whose voice is listened to, and which name each of them has to say. */
    private void listen() {
        boolean hears = hearing.possible();
        boolean named = on() && set("by-name", false);
        Map<UUID, String> voices = new HashMap<>();
        Map<UUID, String> writers = new HashMap<>();
        for (Player p : hears || named ? Bukkit.getOnlinePlayers() : List.<Player>of()) {
            Power own = plugin.powers().get(p);
            if (own == null || problem(p) != null) continue;
            if (named) writers.put(p.getUniqueId(), id(own));
            // (whoever switched it off isn't listened to at all)
            if (!hears || !micOn(p)) continue;
            Hearing.Mic mic = hearing.mic(p.getUniqueId());
            if (mic != Hearing.Mic.NONE) voices.put(p.getUniqueId(), id(own));
            if (mic == Hearing.Mic.ON && hearing.state() == Hearing.State.READY && !told(p) && !speeches.containsKey(p.getUniqueId())) {
                introduce(p, own);
            }
        }
        byName = Map.copyOf(writers);
        hearing.names(voices);
    }

    private boolean micOn(Player p) {
        Byte on = p.getPersistentDataContainer().get(micKey, PersistentDataType.BYTE);
        return on == null || on == 1;
    }

    private boolean told(Player p) {
        return p.getPersistentDataContainer().has(toldKey, PersistentDataType.BYTE);
    }

    /** Before a power listens to somebody for the first time, they are told so, and how to turn it off. */
    private void introduce(Player p, Power power) {
        p.getPersistentDataContainer().set(toldKey, PersistentDataType.BYTE, (byte) 1);
        p.sendMessage(Text.msg(howTo(power)));
        p.sendMessage(Component.text("  Only this server listens, and nothing is recorded. ", NamedTextColor.GRAY).append(flip(false)));
    }

    private Component howTo(Power power) {
        return Component.text(power.displayName(), power.theme().text())
                .append(Component.text(" can hear your voice. Say its name, then anything you like: ", NamedTextColor.GRAY))
                .append(Component.text("\"" + power.displayName() + ", tell me a joke\"", NamedTextColor.YELLOW));
    }

    private Component flip(boolean on) {
        String way = on ? "on" : "off";
        return Component.text(on ? "[Let it listen]" : "[Turn it off]", on ? NamedTextColor.GREEN : NamedTextColor.RED)
                .clickEvent(ClickEvent.runCommand("/power chat mic " + way))
                .hoverEvent(HoverEvent.showText(Component.text(typed() + " mic " + way, NamedTextColor.YELLOW)));
    }

    /** /chat mic, /chat mic on, /chat mic off. Anything longer ("mic check one two") is for the power. */
    private boolean aboutMic(String[] args) {
        return hearing != null && args.length > 0 && args[0].equalsIgnoreCase("mic")
                && (args.length == 1 || args.length == 2 && SWITCH.contains(args[1].toLowerCase(Locale.ROOT)));
    }

    /** @param on null = only show how it is */
    private void mic(Player p, Boolean on) {
        if (on != null) {
            p.getPersistentDataContainer().set(micKey, PersistentDataType.BYTE, (byte) (on ? 1 : 0));
            if (!on) hearing.gone(p.getUniqueId());
        }
        if (!micOn(p)) {
            p.sendMessage(Text.msg(Component.text("Your power doesn't listen to your voice. You can still write to it. ", NamedTextColor.GRAY)
                    .append(flip(true))));
            return;
        }
        Component why = deaf(p);
        Power own = plugin.powers().get(p);
        if (why != null) {
            p.sendMessage(Text.msg(why));
        } else if (own == null) {
            p.sendMessage(Text.msg("You don't have a power yet! Use /power roll to spin.", NamedTextColor.RED));
        } else {
            // (they have read it now, so nobody needs to tell them again)
            p.getPersistentDataContainer().set(toldKey, PersistentDataType.BYTE, (byte) 1);
            p.sendMessage(Text.msg(howTo(own)));
            p.sendMessage(Component.text("  While you two are talking, you don't need the name. ", NamedTextColor.GRAY).append(flip(false)));
        }
    }

    /** Why no power can hear this player right now, or null when theirs can. */
    private Component deaf(Player p) {
        String status = voiceStatus();
        if (!hearing.possible()) {
            Component no = Component.text("Powers can't hear voices on this server, but they read every word you write.", NamedTextColor.GRAY);
            return p.hasPermission(ADMIN) ? no.append(Component.text(" " + status, NamedTextColor.GOLD)) : no;
        }
        if (hearing.state() == Hearing.State.DOWNLOADING) {
            return Component.text("The powers are still learning to hear (" + hearing.percent() + "%). Try again in a few minutes.",
                    NamedTextColor.GRAY);
        }
        if (Clients.bedrock(p)) {
            return Component.text("Bedrock Edition has no Simple Voice Chat, so your power can't hear you, but it reads every word you write.",
                    NamedTextColor.GRAY);
        }
        return switch (hearing.mic(p.getUniqueId())) {
            case NONE -> Component.text("To talk to your power out loud you need the mod Simple Voice Chat in your game. ", NamedTextColor.GRAY)
                    .append(Component.text("[Get it]", NamedTextColor.AQUA)
                            .clickEvent(ClickEvent.openUrl(MOD_PAGE))
                            .hoverEvent(HoverEvent.showText(Component.text(MOD_PAGE, NamedTextColor.YELLOW))));
            case OFF -> Component.text("Simple Voice Chat is off or muted in your game (press V to open its menu). Turn it on, and your "
                    + "power hears you.", NamedTextColor.GRAY);
            case ON -> null;
        };
    }

    /** One line for admins (/power version): whether the powers can hear on this server, and what is missing if they can't. */
    public String voiceStatus() {
        if (hearing == null || !on()) return "The powers can't hear voices: talking to them is off (chat.enabled).";
        if (!set("microphone.enabled", true)) return "The powers can't hear voices: it is turned off (chat.microphone.enabled).";
        if (!hearing.linked()) {
            return "The powers can't hear voices: that needs the plugin Simple Voice Chat on this server (" + MOD_PAGE + ").";
        }
        return switch (hearing.state()) {
            case READY -> "The powers can hear the voices of players with the mod Simple Voice Chat.";
            case LOADING -> "The powers can hear in a moment: the speech program is starting.";
            case ASLEEP -> "The powers can hear as soon as somebody with Simple Voice Chat and a microphone is online.";
            case DOWNLOADING -> "The powers are learning to hear: the speech program is " + hearing.percent() + "% downloaded.";
            case BROKEN -> "The powers can't hear voices: " + hearing.reason() + ".";
            case OFF -> "The powers can hear in a moment.";
        };
    }

    // ------------------------------------------------------------------ by name in the normal chat (2.5.0)

    /** chat.by-name: "Ember, tell me a joke" in the normal chat goes to the player's power, and nobody else sees it. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        String name = byName.get(p.getUniqueId());
        String rest = name == null ? null : Calls.written(PlainTextComponentSerializer.plainText().serialize(e.message()), name);
        if (rest == null) return;
        e.setCancelled(true);
        String[] words = (name + " " + rest).trim().split("\\s+");
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (p.isOnline()) run(p, words);
            });
        } catch (IllegalPluginAccessException ex) {
            // the plugin is being switched off
        }
    }

    // ------------------------------------------------------------------ the answer

    private void answer(Player p, Power power, String message, boolean spoken) {
        if (!p.isOnline() || !on() || !plugin.powers().pluginOn()) return;
        boolean own = plugin.powers().get(p) == power;
        long now = System.currentTimeMillis();
        Talk talk = talk(p, power);
        if (spoken && own && !talk.serious(message, new Now(p, power, talk))) {
            Talk.Answer first = talk.voice();
            if (first != null) {
                // the first time a power hears its player's voice, it says so before it answers
                say(p, power, talk, first, 0.5f);
                goOn(p, first);
                if (!message.isEmpty()) Bukkit.getScheduler().runTaskLater(plugin, () -> answer(p, power, message, true), AFTER_VOICE);
                return;
            }
        }
        Talk.Answer a = !own && !any(p) ? talk.stranger() : message.isEmpty() ? talk.poke(now)
                : talk.answer(message, new Now(p, power, talk), now);
        say(p, power, talk, a, 0.5f);
        if (spoken && own) goOn(p, a);
    }

    /** After an answer the two of them go on talking for a while: until then the player doesn't need the power's name. */
    private void goOn(Player p, Talk.Answer a) {
        double seconds = num("microphone.conversation-seconds", 10);
        if (seconds <= 0 || GOODBYES.contains(a.topic())) {
            hearing.close(p.getUniqueId());
            return;
        }
        // (the time to read the answer comes on top, and an offer like "do you want to hear it?" takes some thinking)
        hearing.open(p.getUniqueId(), Math.round(seconds * 1000) + a.line().length() * READING + (a.offer() ? 5000 : 0));
    }

    /** The conversation between a player and a power. */
    private Talk talk(Player p, Power power) {
        return talks.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Power.class))
                .computeIfAbsent(power, k -> new Talk(lines, brain, names, rarities, id(power)));
    }

    /** The power says this: in the chat, with its voice, and its orb moves along with the words. */
    private void say(Player p, Power power, Talk talk, Talk.Answer a, float volume) {
        // (built for this player: their own keys, and the icons only if they have the pack)
        try (Clients.View v = Clients.view(p)) {
            p.sendMessage(name(power, talk, System.currentTimeMillis()).append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                    .append(text(new Now(p, power, talk), a)));
        }
        if (set("sound", true)) {
            // every power has its own voice: deeper with every rarity, and a little different from its neighbours
            float voice = VOICE[Math.min(VOICE.length - 1, power.rarity().ordinal())] + (power.ordinal() * 7 % 9 - 4) * 0.012f;
            Sounds.playTo(p, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.PLAYERS, volume, voice);
        }
        if (plugin.powers().get(p) == power && set("orb-speaks", true)) plugin.aura().speak(p, a.line().length() / 14);
    }

    // ------------------------------------------------------------------ the first words

    /** True if a power speaks first when a player gets it (chat.first-words). */
    public boolean speaksFirst() {
        return on() && set("first-words", true);
    }

    /** A player loses this power, to another one or to none: the next one will have something to say about that. */
    public void lost(Player p, Power power) {
        had.put(p.getUniqueId(), power);
        if (hearing != null) hearing.close(p.getUniqueId());
    }

    /**
     * A player has just got this power (Reveal): it speaks first, as soon as the big title with its name is gone. The rarer it
     * is, the longer and the more arrogant its first words are.
     */
    public void meet(Player p, Power power) {
        hush(p);
        Power old = had.remove(p.getUniqueId());
        if (!speaksFirst()) return;
        Talk talk = talk(p, power);
        List<Talk.Answer> parts = talk.meet(old == null || old == power ? null : id(old),
                heard.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>()));
        if (parts.isEmpty()) return;
        Speech speech = new Speech(p, power, talk, parts);
        speeches.put(p.getUniqueId(), speech);
        speech.runTaskTimer(plugin, 1L, 1L);
    }

    /** Nothing more of a power's first words: the player interrupts it, left, or has another power now. */
    private void hush(Player p) {
        Speech speech = speeches.remove(p.getUniqueId());
        if (speech != null) speech.cancel();
    }

    /** A piece of a sentence for the screen: something the power says, or something it does. */
    private record Piece(String text, boolean does) {}

    /** A power's first words, one after another: in the chat, and piece by piece on the screen like the subtitles of a film. */
    private final class Speech extends BukkitRunnable {
        private final Player p;
        private final Power power;
        private final Talk talk;
        private final Deque<Talk.Answer> parts;
        /** What is still to come of the sentence it is saying. */
        private final Deque<Piece> pieces = new ArrayDeque<>();
        /** Ticks until the next piece. */
        private int left = TITLE;
        private boolean begun;

        Speech(Player p, Power power, Talk talk, List<Talk.Answer> parts) {
            this.p = p;
            this.power = power;
            this.talk = talk;
            this.parts = new ArrayDeque<>(parts);
        }

        @Override
        public void run() {
            if (--left > 0) return;
            // (they may have rolled again, lost it or gone to a world without powers in the meantime)
            if (!p.isOnline() || plugin.powers().get(p) != power || problem(p) != null) {
                stop();
                return;
            }
            if (pieces.isEmpty()) {
                Talk.Answer next = parts.poll();
                if (next == null) {
                    p.sendMessage(hint(power));
                    stop();
                    return;
                }
                begun = true;
                say(p, power, talk, next, 0.8f);
                pieces.addAll(pieces(new Now(p, power, talk), next));
            }
            Piece piece = pieces.poll();
            if (piece == null) return;
            // long enough to read it
            left = Math.max(26, 16 + piece.text().length());
            if (set("first-words-on-screen", true)) {
                Component text = piece.does()
                        ? Component.text(piece.text(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, true)
                        : Component.text(piece.text(), light(power));
                p.showTitle(Title.title(Component.empty(), text,
                        Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(left * 50L - 100), Duration.ofMillis(250))));
            }
        }

        private void stop() {
            cancel();
            speeches.remove(p.getUniqueId(), this);
        }
    }

    /** What it says, cut into pieces that fit on the screen. */
    private static List<Piece> pieces(Now facts, Talk.Answer a) {
        List<Piece> out = new ArrayList<>();
        String[] parts = a.line().split("\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            String rest = PlainTextComponentSerializer.plainText().serialize(facts.fill(parts[i], a)).trim();
            while (rest.length() > WIDTH) {
                // after a sentence if there is one, else after a comma, else between two words in the middle
                int cut = after(rest, ".!?\"");
                if (cut < WIDTH / 3) cut = after(rest, ",:;");
                if (cut < WIDTH / 3) cut = rest.lastIndexOf(' ', Math.min(WIDTH, rest.length() / 2 + 4));
                if (cut <= 0) cut = WIDTH;
                out.add(new Piece(rest.substring(0, cut).trim(), i % 2 == 1));
                rest = rest.substring(cut).trim();
            }
            if (!rest.isEmpty()) out.add(new Piece(rest, i % 2 == 1));
        }
        return out;
    }

    /** The last space within the width of the screen that comes after one of these signs, or -1. */
    private static int after(String text, String signs) {
        for (int i = Math.min(WIDTH, text.length() - 1); i > 0; i--) {
            if (text.charAt(i) == ' ' && signs.indexOf(text.charAt(i - 1)) >= 0) return i;
        }
        return -1;
    }

    /** A light shade of a power's colour: everything it says is written in it. */
    private static TextColor light(Power power) {
        return TextColor.lerp(0.3f, NamedTextColor.WHITE, power.theme().text());
    }

    /** The power's name in front of what it says. Pointing at it shows its character, clicking it writes back. */
    private Component name(Power power, Talk talk, long now) {
        TextColor color = power.theme().text();
        int pride = Math.min(6, power.rarity().stars());
        String mood = switch (talk.mood(now)) {
            case 0 -> "fine with you";
            case 1 -> "annoyed with you";
            default -> "not talking to you until you say sorry";
        };
        TextComponent.Builder about = Component.text().append(power.rarity().display());
        List<String> nature = lines.get(id(power), "nature");
        if (!nature.isEmpty()) about.append(Component.newline()).append(Component.text(nature.get(0), NamedTextColor.GRAY));
        about.append(Component.newline())
                .append(Component.text("Pride: ", NamedTextColor.DARK_GRAY))
                .append(Component.text("■".repeat(pride) + "□".repeat(6 - pride), color))
                .append(Component.newline())
                .append(Component.text("Mood: ", NamedTextColor.DARK_GRAY))
                .append(Component.text(mood, NamedTextColor.GRAY))
                .append(Component.newline())
                .append(Component.text("Click to write back", NamedTextColor.YELLOW));
        Component title = Clients.viewerSeesIcons()
                ? Component.empty().append(Heads.icon(power)).append(Component.text(" "))
                        .append(Component.text(power.displayName(), color).decoration(TextDecoration.BOLD, true))
                : power.title();
        return Component.empty().append(title
                .hoverEvent(HoverEvent.showText(about.build()))
                .clickEvent(ClickEvent.suggestCommand(typed() + " " + id(power) + " ")));
    }

    /** What it says, in a light shade of its colour, and in between what it does (between two stars) in grey. */
    private Component text(Now facts, Talk.Answer a) {
        TextComponent.Builder out = Component.text();
        String[] parts = a.line().split("\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            Component part = facts.fill(parts[i], a);
            if (i % 2 == 0) out.append(part);
            else out.append(Component.text("*", NamedTextColor.GRAY).append(part).append(Component.text("*"))
                    .decoration(TextDecoration.ITALIC, true));
        }
        return out.color(light(facts.power)).build();
    }

    // ------------------------------------------------------------------ facts

    /** What is true in the game right now, for one player and the power they talk to. */
    private final class Now implements Talk.Facts {
        private final Player p;
        private final Power power;
        private final Talk talk;
        private final PowerManager pm = plugin.powers();
        private final Stats stats = plugin.stats();

        Now(Player p, Power power, Talk talk) {
            this.p = p;
            this.power = power;
            this.talk = talk;
        }

        @Override
        public Map<String, String> players() {
            Map<String, String> out = new HashMap<>();
            for (Player other : Bukkit.getOnlinePlayers()) {
                // (nobody finds out this way that somebody invisible is online)
                if (!other.equals(p) && p.canSee(other)) out.put(Brain.bare(other.getName()), other.getName());
            }
            return out;
        }

        @Override
        public List<String> abilities() {
            return List.of(ability(1), ability(2), ability(3));
        }

        @Override
        public boolean moods() {
            return set("moods", true);
        }

        @Override
        public String now(String topic, int slot) {
            World world = p.getWorld();
            boolean sky = world.getEnvironment() == World.Environment.NORMAL;
            return switch (topic) {
                case "ability" -> pm.kills(p) >= pm.requiredKills(power, slot) ? "ability" : "locked";
                case "cooldown" -> cooling().isEmpty() ? "ready" : "cooldown";
                case "passive" -> pm.hasPassive(power) ? "passive" : "nopassive";
                case "kills" -> pm.kills(p) == 0 ? "kills0" : "kills";
                case "streak" -> stats.streak(p) == 0 ? "streak0" : "streak";
                case "mastery" -> !stats.masteryOn() ? "masteryoff" : stats.mastery(p, power) == 0 ? "mastery0" : "mastery";
                case "hear" -> hears();
                case "unlock" -> locked() == 0 ? "unlocked" : "unlock";
                case "healthy" -> p.getHealth() <= most() * 0.3 ? "healthlow" : "health";
                case "time" -> !sky ? "notime" : world.getTime() >= 13000 && world.getTime() < 23000 ? "timenight" : "timeday";
                case "weather" -> !sky ? "noweather" : !world.hasStorm() ? "clear" : world.isThundering() ? "storm" : "rain";
                default -> topic;
            };
        }

        /** Which answer fits "can you hear me?" (2.5.0): facts.js has one for each. */
        private String hears() {
            Hearing.State state = hearing.state();
            if (pm.get(p) != power || Clients.bedrock(p) || !hearing.possible() || state == Hearing.State.OFF
                    || state == Hearing.State.DOWNLOADING) return "hearnot";
            if (!micOn(p)) return "hearoff";
            return switch (hearing.mic(p.getUniqueId())) {
                case NONE -> "hearmod";
                case OFF -> "hearmuted";
                case ON -> "hear";
            };
        }

        /** A piece of a line with everything in { } filled in. */
        Component fill(String text, Talk.Answer a) {
            TextComponent.Builder out = Component.text();
            Matcher blank = Talk.BLANK.matcher(text);
            int at = 0;
            while (blank.find()) {
                if (blank.start() > at) out.append(Component.text(text.substring(at, blank.start())));
                out.append(word(blank.group(1), a));
                at = blank.end();
            }
            if (at < text.length()) out.append(Component.text(text.substring(at)));
            return out.build();
        }

        /** What one of the { } means. {Thing} is the same as {thing}, but with a capital letter. */
        private Component word(String key, Talk.Answer a) {
            String low = key.toLowerCase(Locale.ROOT);
            int slot = Math.max(1, a.slot());
            String text = a.words().get(low);
            if (text == null) {
                switch (low) {
                    case "a1", "a2", "a3" -> {
                        return named(low.charAt(1) - '0');
                    }
                    case "k1", "k2", "k3" -> {
                        return Keys.combo(pm.combo(p, power, low.charAt(1) - '0'), NamedTextColor.YELLOW);
                    }
                    case "ability" -> {
                        return named(slot);
                    }
                    case "key" -> {
                        return Keys.howTo(pm.combo(p, power, slot), slot, NamedTextColor.YELLOW);
                    }
                    default -> text = fact(low, slot, a);
                }
            }
            return Component.text(key.equals(low) ? text : Talk.capital(text));
        }

        private String fact(String what, int slot, Talk.Answer a) {
            Location at = p.getLocation();
            return switch (what) {
                case "player" -> talk.nick() != null ? talk.nick() : p.getName();
                case "power" -> power.displayName();
                case "own" -> pm.get(p) == null ? "nobody" : pm.get(p).displayName();
                case "chance" -> percent(pm.chance(power));
                case "info" -> a.topic().equals("passive") ? pm.passiveDescription(power) : info(slot);
                case "passive" -> power.passive().name();
                case "kills" -> count(pm.kills(p), "kill");
                case "deaths" -> count(stats.deaths(p), "death");
                case "streak" -> count(stats.streak(p), "kill");
                case "best" -> stats.bestStreak(p) == 0 ? "0" : count(stats.bestStreak(p), "kill");
                case "needs" -> count(pm.requiredKills(power, a.topic().equals("unlock") ? locked() : slot), "kill");
                case "next" -> ability(Math.max(1, locked()));
                case "cooling" -> cooling();
                case "mastery" -> Stats.roman(stats.mastery(p, power));
                case "hp" -> Text.num(Math.round(p.getHealth() * 5) / 10.0);
                case "maxhp" -> Text.num(Math.round(most() * 5) / 10.0);
                case "clock" -> clock(p.getWorld().getTime());
                case "world" -> place(p.getWorld());
                case "xyz" -> at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ();
                default -> "...";
            };
        }

        /** The ability in a slot: the player's own one, or the first one of a power that isn't theirs. Null = not chosen yet. */
        private AbilitySpec spec(int slot) {
            int number = pm.get(p) == power ? pm.chosen(p, slot) : power.defaultAbility(slot);
            return number == 0 ? null : pm.spec(power, number);
        }

        private String ability(int slot) {
            AbilitySpec spec = spec(slot);
            return spec == null ? PowerManager.slotLabel(slot) : spec.name();
        }

        private String info(int slot) {
            AbilitySpec spec = spec(slot);
            return spec == null ? "You have not chosen it yet (/power choose)." : spec.description();
        }

        /** An ability's name in the power's colour. Pointing at it shows what it does. */
        private Component named(int slot) {
            return Component.text(ability(slot), power.theme().text())
                    .hoverEvent(HoverEvent.showText(Component.text(info(slot), NamedTextColor.GRAY)));
        }

        /** The slot that is unlocked next, or 0 if all of them are. */
        private int locked() {
            int next = 0;
            for (int slot = 1; slot <= Power.SLOTS; slot++) {
                int need = pm.requiredKills(power, slot);
                if (need > pm.kills(p) && (next == 0 || need < pm.requiredKills(power, next))) next = slot;
            }
            return next;
        }

        /** "Fireball (4 s), Meteor Strike (80 s)", or "" if nothing is recharging. */
        private String cooling() {
            if (pm.get(p) != power) return "";
            List<String> out = new ArrayList<>();
            for (int slot = 1; slot <= Power.SLOTS; slot++) {
                double left = pm.remaining(p, slot);
                if (left > 0) out.add(ability(slot) + " (" + (int) Math.ceil(left) + " s)");
            }
            return String.join(", ", out);
        }

        private double most() {
            AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
            return max == null ? 20 : max.getValue();
        }
    }

    // ------------------------------------------------------------------ small things

    /** "5 kills", "1 kill", "no kills". */
    private static String count(int number, String what) {
        return (number == 0 ? "no" : String.valueOf(number)) + " " + what + (number == 1 ? "" : "s");
    }

    /** 0.013 -> "1.3%". */
    private static String percent(double share) {
        double percent = share * 100;
        return (percent > 0 && percent < 0.05 ? "less than 0.1" : Text.num(Math.round(percent * 10) / 10.0)) + "%";
    }

    /** The time of day in the game: a day begins at 6 in the morning. */
    private static String clock(long time) {
        return String.format(Locale.ROOT, "%d:%02d", (time / 1000 + 6) % 24, time % 1000 * 60 / 1000);
    }

    /** "the Nether"... for the usual worlds, and the name of any other one. */
    private static String place(World world) {
        String name = world.getName();
        World.Environment kind = world.getEnvironment();
        if (name.equalsIgnoreCase("world") && kind == World.Environment.NORMAL) return "the Overworld";
        if (name.endsWith("_nether") && kind == World.Environment.NETHER) return "the Nether";
        if (name.endsWith("_the_end") && kind == World.Environment.THE_END) return "the End";
        return name;
    }
}
