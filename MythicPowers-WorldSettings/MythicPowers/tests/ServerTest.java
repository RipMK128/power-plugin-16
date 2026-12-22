package com.mythicpowers.chat;

import com.mythicpowers.MythicPowers;
import com.mythicpowers.config.ConfigCheck;
import com.mythicpowers.fx.Aura;
import com.mythicpowers.power.*;
import com.mythicpowers.stats.Stats;
import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.events.*;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.logging.*;
import net.kyori.adventure.text.*;
import net.kyori.adventure.text.event.*;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.*;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.*;

/** The real PowerChat on a small imitation of a server: players, a clock, chat and Simple Voice Chat. */
public final class ServerTest {
    static int ok, bad;
    static void check(String what, boolean good) { if (good) ok++; else { bad++; System.out.println("  FAIL  " + what); } }
    // ---- the clock
    record Job(int id, long[] at, long every, Runnable what) { }
    static final List<Job> jobs = new CopyOnWriteArrayList<>(); static long tick; static int ids;
    static BukkitTask later(Runnable r, long in, long every) { Job j = new Job(++ids, new long[]{tick + Math.max(1, in)}, every, r); jobs.add(j); return Fake.of(BukkitTask.class, Map.of("cancel", a -> { jobs.remove(j); return null; }, "getTaskId", a -> j.id)); }
    static void ticks(int n) { for (int i = 0; i < n; i++) { tick++; for (Job j : jobs) if (j.at[0] <= tick && jobs.contains(j)) { if (j.every > 0) j.at[0] = tick + j.every; else jobs.remove(j); j.what.run(); } } }
    static BukkitScheduler clock() { return Fake.of(BukkitScheduler.class, Map.of("runTask", a -> later((Runnable)a[1], 1, 0), "runTaskLater", a -> later((Runnable)a[1], (Long)a[2], 0), "runTaskTimer", a -> later((Runnable)a[1], (Long)a[2], (Long)a[3]), "cancelTask", a -> { jobs.removeIf(j -> j.id == (Integer)a[0]); return null; })); }
    // ---- players
    static final World WORLD = world(); static final List<Player> online = new CopyOnWriteArrayList<>();
    static World world() { UUID id = UUID.randomUUID(); return Fake.of(World.class, Map.of("getName", a -> "world", "getUID", a -> id, "getPlayers", a -> List.copyOf(online), "getEnvironment", a -> World.Environment.NORMAL)); }
    static final class Human { final UUID id = UUID.randomUUID(); final List<Component> got = new ArrayList<>(); final Map<Object, Object> data = new HashMap<>(); double x; boolean admin; Player p; PipelineTest.Who who = new PipelineTest.Who();
        Human(String name, double x) throws Exception { this.x = x; Fake.put(who, "id", id);
            PersistentDataContainer pdc = Fake.of(PersistentDataContainer.class, Map.of("get", a -> data.get(a[0]), "has", a -> data.containsKey(a[0]), "set", a -> { data.put(a[0], a[2]); return null; }, "remove", a -> { data.remove(a[0]); return null; }));
            Map<String, Fake.Does> d = new HashMap<>(); d.put("getUniqueId", a -> id); d.put("getName", a -> name); d.put("isOnline", a -> online.contains(p)); d.put("getWorld", a -> WORLD); d.put("getPersistentDataContainer", a -> pdc); d.put("canSee", a -> true); d.put("hasPermission", a -> admin || a[0].equals("mythicpowers.use")); d.put("getLocation", a -> new Location(WORLD, this.x, 64, 0)); d.put("getHealth", a -> 20.0);
            d.put("sendMessage", a -> { if (a[a.length - 1] instanceof ComponentLike c) got.add(c.asComponent()); return null; }); p = Fake.of(Player.class, d); online.add(p); PipelineTest.online.put(id, who); }
        String all() { StringBuilder b = new StringBuilder(); for (Component c : got) b.append(PlainTextComponentSerializer.plainText().serialize(c)).append('\n'); got.clear(); return b.toString(); }
        boolean clicks(String command) { for (Component c : got) if (find(c, command)) return true; return false; } }
    static boolean find(Component c, String command) { ClickEvent e = c.clickEvent(); if (e != null && String.valueOf(e).contains(command)) return true; for (Component k : c.children()) if (find(k, command)) return true; return false; }
    static MythicPowers plugin; static PowerChat chat; static Hearing hearing; static List<String> log = new CopyOnWriteArrayList<>();
    static Object call(Object on, String m, Object... a) throws Exception { for (Class<?> c = on.getClass(); c != null; c = c.getSuperclass()) for (Method x : c.getDeclaredMethods()) if (x.getName().equals(m) && x.getParameterCount() == a.length) { x.setAccessible(true); return x.invoke(on, a); } throw new NoSuchMethodException(m); }
    /** Lets the speech threads and the server's clock run until the text shows up. */
    static String hear(Human h, int maxTicks) throws Exception { StringBuilder b = new StringBuilder(); for (int i = 0; i < maxTicks; i += 5) { Thread.sleep(8); ticks(5); b.append(h.all()); } return b.toString(); }
    static String speak(Human h, String words, int wait) throws Exception { Map<?, ?> w = (Map<?, ?>)Fake.get(chat, "wrote"); w.clear(); PipelineTest.say(h.who, words, true); Thread.sleep(60); return hear(h, wait); }
    static String write(Human h, String words) throws Exception { ((Map<?, ?>)Fake.get(chat, "wrote")).clear(); chat.run(h.p, words.split(" ")); return hear(h, 40); }

    public static void main(String[] a) throws Exception {
        Path home = Files.createTempDirectory(Path.of(a[0]), "server"), res = Path.of(a[1]);
        Logger logger = Logger.getAnonymousLogger(); logger.setUseParentHandlers(false); logger.addHandler(new Handler() { public void publish(LogRecord r) { log.add(r.getLevel() + " " + r.getMessage() + (r.getThrown() == null ? "" : " " + r.getThrown())); } public void flush() { } public void close() { } });
        VoicechatPlugin[] addon = new VoicechatPlugin[1]; BukkitVoicechatService service = x -> addon[0] = x;
        Plugin mod = Fake.of(Plugin.class, Map.of("isEnabled", x -> true, "getName", x -> "voicechat")); Map<String, Fake.Does> sd = new HashMap<>(); PluginCommand[] talk = new PluginCommand[1];
        sd.put("getScheduler", x -> clockOnce()); sd.put("getOnlinePlayers", x -> List.copyOf(online)); sd.put("getPlayer", x -> online.stream().filter(p -> p.getUniqueId().equals(x[0])).findFirst().orElse(null)); sd.put("getWorld", x -> WORLD); sd.put("getLogger", x -> logger); sd.put("isPrimaryThread", x -> true); sd.put("getPluginCommand", x -> talk[0]);
        sd.put("getPluginManager", x -> Fake.of(PluginManager.class, Map.of("getPlugin", y -> y[0].equals("voicechat") ? mod : null))); sd.put("getServicesManager", x -> Fake.of(ServicesManager.class, Map.of("load", y -> y[0] == BukkitVoicechatService.class ? service : null)));
        Server server = Fake.of(Server.class, sd); Fake.put(Bukkit.class, "server", server);
        Field u = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe"); u.setAccessible(true); plugin = (MythicPowers)u.getType().getMethod("allocateInstance", Class.class).invoke(u.get(null), MythicPowers.class);
        PluginDescriptionFile about; try (InputStream in = Files.newInputStream(res.resolve("plugin.yml"))) { about = new PluginDescriptionFile(in); }
        Fake.put(plugin, "description", about); Fake.put(plugin, "pluginMeta", about); Fake.put(plugin, "classLoader", ServerTest.class.getClassLoader()); Fake.put(plugin, "dataFolder", home.toFile()); Fake.put(plugin, "configFile", home.resolve("config.yml").toFile()); Fake.put(plugin, "logger", logger); Fake.put(plugin, "server", server); Fake.put(plugin, "isEnabled", true); Fake.put(plugin, "configProblems", List.of());
        check("plugin.yml: version and voicechat", about.getVersion().equals("2.5.0") && about.getSoftDepend().contains("voicechat"));

        // ---- an owner's 2.4.0 settings, with changes of their own, are upgraded
        YamlConfiguration old = new YamlConfiguration(); old.load(new File(a[2])); check("starts from a 2.4.0 file", old.getInt("config-version") == 51 && !old.contains("chat.microphone") && old.contains("ascension.seconds")); old.set("ascension.seconds", 45); old.set("mastery.xp-per-kill", 12); old.set("chat.cooldown", 3.5); old.set("chat.moods", false); old.set("unlock.ultimate-kills", 33); old.set("disabled-worlds", List.of("lobby")); old.save(home.resolve("config.yml").toFile());
        plugin.applyDefaults(); String file = Files.readString(home.resolve("config.yml")); FileConfiguration cfg = plugin.getConfig();
        check("upgraded", cfg.getInt("config-version") == 53); check("keeps the owner's changes", cfg.getDouble("chat.cooldown") == 3.5 && !cfg.getBoolean("chat.moods") && cfg.getInt("unlock.ultimate-kills") == 33 && cfg.getStringList("disabled-worlds").equals(List.of("lobby")));
        String general = file.substring(0, file.indexOf("\npowers:")); check("ascending is out of the file: " + general.lines().filter(l -> l.toLowerCase().matches(".*(ascen|souls|bounty|wings).*")).toList(), !cfg.contains("ascension") && !cfg.contains("streaks.bounty-souls") && !cfg.contains("mastery.xp-per-ascension") && general.lines().noneMatch(l -> l.toLowerCase().matches(".*(ascen|souls|bounty|wings).*")));
        check("streaks and mastery stay", cfg.getBoolean("streaks.enabled") && cfg.getBoolean("streaks.announce") && cfg.getInt("mastery.xp-per-kill") == 12);
        check("the list at the top counts right", file.contains("#    16. streaks, mastery") && file.contains("#    17. chat") && file.contains("#    18. powers") && file.contains("#  17. CHAT") && file.contains("18. POWERS") && !file.contains("19. "));
        check("new settings are in the file, explained", file.contains("\n  microphone:\n") && file.contains("    conversation-seconds: 10.0") && file.contains("/chat mic off turns it off") && file.contains("  by-name: false")); check("no problems found", problems(cfg).isEmpty());
        plugin.reloadConfig(); plugin.applyDefaults(); check("upgrading twice changes nothing", Files.readString(home.resolve("config.yml")).equals(file));
        YamlConfiguration first = new YamlConfiguration(); first.load(new File(a[2])); first.set("config-version", 52); first.set("chat.microphone.enabled", false); first.save(home.resolve("config.yml").toFile()); plugin.reloadConfig(); plugin.applyDefaults(); check("the first 2.5.0 is upgraded too", !plugin.getConfig().contains("ascension") && plugin.getConfig().getInt("config-version") == 53 && !plugin.getConfig().getBoolean("chat.microphone.enabled") && problems(plugin.getConfig()).isEmpty()); Files.writeString(home.resolve("config.yml"), file); plugin.reloadConfig(); plugin.applyDefaults();
        cfg = plugin.getConfig(); cfg.set("chat.microphone.players-at-once", 99); check("a wrong number is reported", problems(cfg).size() == 1); cfg.set("chat.microphone.players-at-once", 4); cfg.set("chat.cooldown", 1.5); cfg.set("chat.moods", true);

        Fake.put(plugin, "powers", new PowerManager(plugin)); Fake.put(plugin, "stats", new Stats(plugin)); Fake.put(plugin, "aura", new Aura(plugin)); jobs.clear();
        chat = new PowerChat(plugin); Fake.put(plugin, "chat", chat); Constructor<PluginCommand> pc = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class); pc.setAccessible(true); talk[0] = pc.newInstance("chat", plugin);
        PipelineTest.Library lib = new PipelineTest.Library(); PowerChat c0 = chat; Hearing real = (Hearing)Fake.get(chat, "hearing"); check("the real speech files aren't touched before Simple Voice Chat is there", real.state() == Hearing.State.OFF && !Files.exists(home.resolve("speech"))); real.stop();
        hearing = new Hearing(logger, (Calls)Fake.get(chat, "calls"), lib, s -> { try { call(c0, "said", s); } catch (Exception ex) { log.add("SEVERE " + ex); } }); Fake.put(chat, "hearing", hearing);
        chat.start(); check("registered with Simple Voice Chat", addon[0] != null && addon[0].getPluginId().equals("mythicpowers")); check("status: not connected yet", chat.voiceStatus().contains("needs the plugin Simple Voice Chat"));
        addon[0].initialize(PipelineTest.API); addon[0].registerEvents(new EventRegistration() { @SuppressWarnings("unchecked") public <T extends Event> void registerEvent(Class<T> t, Consumer<T> c, int p) { PipelineTest.listener = (Consumer<MicrophonePacketEvent>)c; } });
        PipelineTest.state(hearing, Hearing.State.ASLEEP); check("status: waiting", chat.voiceStatus().contains("as soon as somebody"));

        Human mia = new Human("Mia", 0), tom = new Human("Tom", 500); plugin.powers().set(mia.p, Power.fromId("ember")); plugin.powers().set(tom.p, Power.fromId("void")); tom.who.installed = false; mia.all(); tom.all();
        ticks(20); PipelineTest.state(hearing, Hearing.State.READY); check("status: ready", chat.voiceStatus().contains("can hear the voices"));
        check("not told yet: nothing she says is used", !speak(mia, "ember tell me a joke", 10).contains("You →")); ticks(20); boolean off = mia.clicks("mic off"); String intro = mia.all();
        check("is told first, with a way out: " + intro.replace("\n", " / "), intro.contains("Ember can hear your voice") && intro.contains("nothing is recorded") && off); ticks(200); check("...only once", mia.all().isEmpty()); check("Tom has no mod: not told", tom.all().isEmpty());

        String t = speak(mia, "ember tell me a joke", 130); check("a whole exchange by voice:\n" + t, t.contains("♪ You → Ember: Tell me a joke") && t.split("Ember »").length == 3); System.out.println("  " + t.trim().replace("\n", "\n  "));
        t = speak(mia, "another one", 60); check("goes on without the name: " + t, t.contains("You → Ember: Another one") && t.split("Ember »").length == 2); check("others see nothing", tom.all().isEmpty());
        t = speak(mia, "ember what is twelve times twelve", 60); check("sums by voice: " + t, t.contains("What is 12 times 12?") && t.contains("144")); t = speak(mia, "ember can you hear me", 60); check("can you hear me: " + t, t.contains("You → Ember: Can you hear me?") && t.split("Ember »").length == 2 && !t.contains("not hear") && !t.contains("doesn't reach"));
        tom.x = 10; tom.who.installed = true; check("a friend is close: 'lets go mining' is for them", speak(mia, "lets go mining", 60).isEmpty()); check("...but her power's name still works", speak(mia, "ember tell me a story", 60).contains("Tell me a story")); tom.x = 500; tom.who.installed = false;
        speak(mia, "bye ember", 60); check("after goodbye the name is needed again", speak(mia, "what about you", 60).isEmpty());
        t = write(mia, "mic off"); check("/chat mic off: " + t, t.contains("doesn't listen")); ticks(20); int pieces = PipelineTest.listened.get(); check("...and it doesn't", speak(mia, "ember tell me a joke", 60).isEmpty()); check("...her voice isn't even looked at", PipelineTest.listened.get() == pieces); t = write(mia, "ember can you hear me"); check("...and it says so: " + t, t.contains("/chat mic on"));
        t = write(mia, "mic on"); check("/chat mic on: " + t, t.contains("Ember can hear your voice")); ticks(20); check("...hears again", speak(mia, "ember hello", 60).contains("You → Ember: Hello"));
        mia.who.muted = true; check("muted in the mod", write(mia, "mic").contains("off or muted")); check("...the power knows", write(mia, "ember can you hear me").contains("off or muted")); mia.who.muted = false;
        t = write(tom, "mic"); check("no mod: " + t, t.contains("you need the mod Simple Voice Chat")); check("no mod: the power knows", write(tom, "void can you hear me").contains("Simple Voice Chat")); check("typing still works", write(tom, "void hello").contains("You → Void: hello")); check("'mic check' is for the power", write(tom, "mic check one two").contains("You → Void: mic check one two"));
        chat.lost(mia.p, plugin.powers().get(mia.p)); plugin.powers().set(mia.p, Power.fromId("reaper")); ticks(20); mia.all(); check("a new power: the old name is over", speak(mia, "ember tell me a joke", 60).isEmpty()); t = speak(mia, "reaper hello", 130); check("...and the new one listens: " + t, t.contains("You → Reaper: Hello") && t.contains("Reaper »"));
        List<String> tab = chat.complete(mia.p, new String[]{"m"}); check("tab: mic", tab.equals(List.of("mic"))); check("tab: on, off", chat.complete(mia.p, new String[]{"mic", "o"}).equals(List.of("on", "off")));

        t = write(mia, "how many souls do i have"); check("no power talks about souls anymore: " + t, !t.toLowerCase().contains("ascend") && !t.contains("of the 100")); t = write(mia, "what is my mastery"); check("mastery stays: " + t, t.toLowerCase().contains("mastery") && !t.contains("...")); t = write(mia, "help"); check("help doesn't offer souls: " + t, !t.contains("souls"));
        // ---- by name in the normal chat
        Function<String, Boolean> type = s -> { try { AsyncChatEvent e = event(mia.p, s); chat.onChat(e); return e.isCancelled(); } catch (Exception ex) { throw new RuntimeException(ex); } };
        ticks(20); check("by-name is off: chat stays public", !type.apply("Reaper, tell me a joke")); cfg.set("chat.by-name", true); ticks(20); mia.all(); ((Map<?, ?>)Fake.get(chat, "wrote")).clear();
        check("by-name: goes to the power", type.apply("Reaper, tell me a joke")); t = hear(mia, 60); check("...and is answered: " + t, t.contains("You → Reaper: tell me a joke") && t.contains("Reaper »")); check("by-name: about it stays public", !type.apply("reaper is so cool")); check("by-name: other chat stays public", !type.apply("hello everyone"));

        // ---- turned off, quit, stopped
        cfg.set("chat.microphone.enabled", false); chat.reload(); check("turned off in the settings", PipelineTest.state(hearing, Hearing.State.OFF) && chat.voiceStatus().contains("chat.microphone.enabled")); check("...players are told", write(mia, "mic").contains("can't hear voices on this server")); mia.admin = true; check("...admins are told why", write(mia, "mic").contains("chat.microphone.enabled")); mia.admin = false;
        cfg.set("chat.microphone.enabled", true); chat.reload(); PipelineTest.state(hearing, Hearing.State.READY); chat.forget(mia.p); online.remove(mia.p); ticks(40); chat.stop(); check("stopped", lib.shut == lib.opened && lib.opened == 2);
        check("no errors in the log: " + errors(), errors().isEmpty());
        System.out.println("server: " + ok + " passed, " + bad + " failed"); System.exit(bad == 0 ? 0 : 1);
    }
    /** Only a real server knows that paper is an item. */
    static List<ConfigCheck.Problem> problems(FileConfiguration c) { return ConfigCheck.run(c).stream().filter(p -> !p.path().equals("reroll-card.material")).toList(); }
    static List<String> errors() { return log.stream().filter(x -> !x.startsWith("INFO") && !x.contains("reroll-card.material") && !x.contains("1 problem in config.yml")).toList(); }
    private static BukkitScheduler one; static BukkitScheduler clockOnce() { return one == null ? one = clock() : one; }
    static AsyncChatEvent event(Player p, String s) throws Exception { for (Constructor<?> k : AsyncChatEvent.class.getDeclaredConstructors()) { k.setAccessible(true); Object[] v = new Object[k.getParameterCount()]; Class<?>[] y = k.getParameterTypes(); for (int i = 0; i < v.length; i++) v[i] = y[i] == boolean.class ? true : y[i] == Player.class ? p : y[i] == Set.class ? new HashSet<>() : y[i] == Component.class ? Component.text(s) : null; return (AsyncChatEvent)k.newInstance(v); } return null; }
}
