package com.mythicpowers.chat;

import java.nio.file.*;
import java.util.*;

public final class MeantTest {
    static int ok, bad;
    static void check(String what, boolean good) { if (good) ok++; else { bad++; System.out.println("  FAIL  " + what); } }
    static Lines lines = new Lines(); static Brain brain; static Calls calls; static Map<String, String> names = new TreeMap<>(), rarities = new HashMap<>();
    static final Talk.Facts FACTS = new Talk.Facts() {
        public Map<String, String> players() { return Map.of("steve", "Steve", "alex", "Alex"); } public List<String> abilities() { return List.of("Scorch Beam", "Firebreath", "Magma Rain"); }
        public boolean moods() { return true; } public String now(String t, int s) { return t; } };
    static Talk talk(String n) { return new Talk(lines, brain, names, rarities, n); }
    static String say(String power, String said, boolean open, boolean company) { return Meant.message(calls, said, open, company, power, talk(power), FACTS); }

    public static void main(String[] a) throws Exception {
        for (String f : List.of("words", "facts", "first-words", "common", "rare", "epic", "legendary", "mythic", "voidborn")) lines.read(Files.readString(Path.of(a[0], f + ".js")));
        for (String n : lines.section("calls").keySet()) { names.put(n, Talk.capital(n)); rarities.put(n, "common"); }
        check("every power has its own mishearings (" + names.size() + ")", names.size() == 50);
        brain = new Brain(lines, names.keySet()); calls = new Calls(lines);
        int alternatives = 0, missed = 0; List<String> which = new ArrayList<>();
        for (String n : names.keySet()) {
            for (boolean company : new boolean[]{false, true}) {
                String w = company ? " (others near)" : "";
                check(n + w + ": joke", "Tell me a joke".equals(say(n, n + " tell me a joke", false, company)));
                check(n + w + ": hey", "Hey what are your abilities".equalsIgnoreCase(String.valueOf(say(n, "hey " + n + " what are your abilities", false, company)).replace("?", "")));
                check(n + w + ": only the name", "".equals(say(n, n, false, company)));
                check(n + w + ": hello", say(n, "hello " + n, false, company) != null);
                check(n + w + ": without its name", say(n, "tell me a joke", false, company) == null);
                check(n + w + ": sum", String.valueOf(say(n, n + " what is two plus two", false, company)).equals("What is 2 plus 2?"));
            }
            for (String alt : lines.get("calls", n)) {
                alternatives++;
                if (!"Tell me a joke".equals(say(n, alt + " tell me a joke", false, false))) { missed++; which.add(n + "/" + alt); }
                check(n + " misheard as " + alt + ", alone, only the name", "".equals(say(n, alt, false, false)));
                boolean split = alt.replace(" ", "").replace("'", "").equals(n); check(n + " misheard as " + alt + ", others near, only the name", split == (say(n, alt, false, true) != null));
            }
        }
        check("every mishearing is understood: " + (alternatives - missed) + " of " + alternatives + " " + which, missed == 0);
        // a conversation: no name needed
        check("open: joke", "Tell me a joke".equals(say("ember", "tell me a joke", true, false))); check("open: question", "How are you?".equals(say("ember", "how are you", true, false)));
        check("open: something unknown, alone", say("ember", "the purple cow jumps", true, false) != null); check("open: something unknown, others near", say("ember", "the purple cow jumps", true, true) == null);
        check("open: joke, others near", say("ember", "tell me a joke", true, true) != null); check("open: talking to a friend", say("ember", "lets go mining", true, true) == null);
        for (String n : List.of("the", "huh", "uh", "hm", "the the", "a")) { check("noise '" + n + "'", say("ember", n, true, false) == null); }
        Talk offers = talk("ember"); check("yes to an offer, others near", offers.answer("tell me a story", FACTS, 0) != null);
        check("sum", talk("ember").answer(say("ember", "ember what is twelve times twelve", false, false), FACTS, 0).words().toString().contains("144"));
        // ordinary voice chat with friends near, nobody talks to a power
        List<String> chatter = List.of("i found diamonds", "wait for me", "where are you", "the window is open", "vote for me", "go to the dragon", "ian is lagging again", "sarah where are you", "my current base is over there", "trevor come here", "can you support me",
            "five more minutes", "george has my sword", "henry got killed", "i need more iron", "watch out creeper", "lets go to the nether", "i have a gym class tomorrow", "joe stop that", "the service is down", "avoid the lava", "gravity pulls you down", "the empire is big",
            "come to spawn", "give me some food", "nice base bro", "who took my stuff", "i am low on hearts", "run run run", "that was close", "do you have arrows", "my game crashed", "simon says jump", "brief break", "levi has the map", "the monitor is black", "neon lights are cool",
            "race you to the portal", "false alarm", "i vote yes", "echo is annoying on your mic", "turn left at the tower", "monster behind you", "get in the boat", "one more try", "lets fight the wither", "i died again", "my keeper is broken", "the reef looks nice", "wait what");
        int wrong = 0, all = 0; Map<String, Integer> by = new TreeMap<>(); List<String> ex = new ArrayList<>();
        for (String n : names.keySet()) for (String c : chatter) { all++; String m = say(n, c, false, true); if (m != null) { wrong++; by.merge(c, 1, Integer::sum); if (ex.size() < 12) ex.add(n + " <- " + c); } }
        System.out.println("  chatter that reached a power by mistake: " + wrong + " of " + all + "  " + ex);
        check("ordinary chatter is ignored (under 0.5%)", wrong * 200 < all);
        // chat.by-name
        String[][] typed = {{"ember, tell me a joke", "tell me a joke"}, {"Ember: hi", "hi"}, {"@ember hello", "hello"}, {"hey ember, how are you", "hey how are you"}, {"ember", null}, {"ember is so cool", null}, {"hey ember is so cool", null}, {"I like ember, it's good", null}, {"embr, joke", "joke"}, {"lol", null}, {"december, really", null}};
        for (String[] t : typed) { String got = Calls.written(t[0], "ember"); check("typed '" + t[0] + "' -> " + got, Objects.equals(got, t[1])); }
        // the first time it hears a voice, once
        for (String r : Talk.RANKS) { String n = names.keySet().iterator().next(); Map<String, String> as = new HashMap<>(rarities); as.put(n, r); Talk t = new Talk(lines, brain, names, as, n); Talk.Answer v = t.voice(); check("first voice line, " + r, v != null && !v.line().isBlank() && t.voice() == null); }
        for (String k : List.of("hear", "hearmod", "hearoff", "hearmuted", "hearnot")) check("facts.js has " + k, lines.has("all", k));
        System.out.println("understanding: " + ok + " passed, " + bad + " failed"); System.exit(bad == 0 ? 0 : 1);
    }
}
