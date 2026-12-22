package com.mythicpowers.chat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One player's conversation with one power (2.3.0, /chat): it picks what the power says. It remembers what was said already
 * (no line comes twice before all of them were used), what the power just asked, and whether the player made it angry.
 * <p>
 * Like Brain it knows nothing about Minecraft: what is true in the game right now it asks its Facts. chat/try-chat.html does
 * exactly the same in a browser, so whoever changes one of them has to change the other one too.
 */
final class Talk {

    /** From the most humble to the proudest. */
    static final List<String> RANKS = List.of("common", "rare", "epic", "legendary", "mythic", "voidborn");
    /** How many rude messages a power of each rarity takes before it stops talking, and how many "sorry" it wants then. */
    private static final double[] PATIENCE = {5, 4, 3, 3, 2, 2};
    private static final int[] SORRIES = {1, 1, 1, 2, 2, 3};
    /** After this long nobody is angry anymore (10 minutes). */
    private static final long CALM_AFTER = 600_000L;

    /** Topics about the game: the answer is in facts.js, and which one it is depends on what is true right now (Facts.now). */
    private static final Set<String> FACTS = Set.of("abilities", "ability", "cooldown", "passive", "keys", "kills", "streak",
            "stats", "mastery", "unlock", "healthy", "time", "weather", "where", "coin", "dice", "maths", "pick", "hear");
    /** These are never a game: they come before everything else, and every power answers them kindly (see facts.js). */
    private static final Set<String> SERIOUS = Set.of("care", "harsh", "nope", "outside");
    /** "Another one!" means the same again after these. */
    private static final Set<String> AGAIN = Set.of("joke", "roast", "story", "secret", "sing", "talk", "advice", "motivate",
            "coin", "dice");
    /** What the proudest powers sometimes want a "please" for. */
    private static final Set<String> FAVOURS = Set.of("joke", "story", "secret", "sing");
    /** An answer like that to "Want to hear the rest?" means yes. */
    private static final Set<String> AGREE = Set.of("yes", "ok", "more", "please", "really", "why", "wow");
    /** Two other powers in one message about these: the player wants to know which one is better. */
    private static final Set<String> COMPARED = Set.of("strongest", "versus", "power");
    /** What a power calms down from. */
    private static final Set<String> KIND = Set.of("praise", "thanks", "love", "hug", "sorry", "friend");
    /** What everybody says all the time, to anybody. */
    private static final Set<String> SMALL = Set.of("yes", "no", "ok", "laugh", "wow", "hello", "bye", "night", "brb", "back",
            "repeat", "really", "why");
    /** What players talk about with each other while they play: "watch out!", "where are you?", "I have five diamonds". */
    private static final Set<String> PLAYING = Set.of("mining", "food", "mobs", "animals", "fight", "won", "died", "server", "weather",
            "time", "where", "doing", "orb", "scared", "help", "hungry", "tired", "angry", "happy", "bored", "cheat", "test", "school",
            "games", "holiday", "birthday", "slang", "target", "say");

    /** The power's own words: {sound}, {you}... and what they are for a power that has no page of its own. */
    private static final Map<String, String> OWN = Map.of("you", "friend", "sound", "*hums*", "thing", "a good fight",
            "bad", "a boring day", "do", "win this", "home", "a place without a name");

    private static final Pattern OFFER = Pattern.compile("\\s*\\[([a-z]+)]$");
    static final Pattern BLANK = Pattern.compile("\\{([A-Za-z0-9]+)}");

    private static final Pattern CALL = Pattern.compile(
            "^(.*?)\\b(call me|my name is|my name's|my names)\\s+([\\p{L}\\p{N}_]+)", Pattern.CASE_INSENSITIVE);
    private static final Set<String> NO_NAMES = Set.of("a", "an", "the", "when", "if", "what", "later", "back", "that", "this",
            "it", "by", "your", "my", "not", "maybe", "crazy", "now", "tomorrow", "again", "tonight", "soon", "on", "at", "in",
            "for", "with", "names", "whatever", "something", "stupid", "like", "so", "too", "and", "or", "please", "out");
    private static final Set<String> TITLES = Set.of("king", "queen", "master", "lord", "boss", "god", "goddess", "sir", "daddy",
            "lady", "emperor", "majesty", "highness", "owner", "chief", "captain", "prince", "princess");
    /** "why do you call me...", "don't call me...": those give no name. */
    private static final Set<String> NOT_CALLING = Set.of("dont", "don't", "never", "stop", "u", "they", "people", "he", "she",
            "everyone", "always", "to", "not", "friends", "who", "ever");
    private static final Set<String> CALLING = Set.of("can", "could", "will", "would", "if", "should", "please");

    private static final Pattern SUM = Pattern.compile("^(?:(?:hey|ok|so|and|whats|what's|what is|how much is|calculate|calc|solve)\\s+)*"
            + "(-?\\d{1,9}(?:\\.\\d{1,4})?)\\s*(\\+|-|\\*|x|\u00d7|/|\u00f7|plus|minus|times|divided by|multiplied by)\\s*"
            + "(-?\\d{1,9}(?:\\.\\d{1,4})?)\\s*(?:=|equals)?\\s*\\??$");

    private static final Pattern LEAD = Pattern.compile("^.*\\b(?:should i|should we|shall i|shall we|would you rather|do you prefer|"
            + "do you like|better|prefer|pick|choose|do i|do we|is it|between|would win|stronger|cooler|faster|scarier)\\b[:,]?\\s*",
            Pattern.CASE_INSENSITIVE);
    /** "me or you?" is nothing to pick from: a power has an opinion about that. */
    private static final Set<String> PEOPLE = Set.of("me", "you", "u", "i", "us", "we", "him", "her", "them", "myself", "yourself");

    /** What the power knows about the game right now. */
    interface Facts {
        /** The names of the other players online, in small letters, and how they are really written. */
        Map<String, String> players();

        /** The names of the power's three abilities. */
        List<String> abilities();

        /** Whether powers can be offended (chat.moods). */
        boolean moods();

        /** Which line of facts.js answers this topic right now: "ready" for "cooldown" when nothing is recharging. */
        String now(String topic, int slot);
    }

    /**
     * What the power says.
     *
     * @param topic  what it is about
     * @param line   the text. *stars* are something it does, and {words} still have to be filled in
     * @param words  what some of those {words} are; the others are facts from the game (see PowerChat)
     * @param slot   the ability it is about, or 0
     * @param offer  it asked something, and "yes" answers it
     */
    record Answer(String topic, String line, Map<String, String> words, int slot, boolean offer) {}

    private final Lines lines;
    private final Brain brain;
    /** The names of the powers in small letters, how they are written, and their rarity in small letters. */
    private final Map<String, String> names;
    private final Map<String, String> rarities;
    private final String self;
    private final String rarity;
    private final int rank;

    /** What wasn't said yet about each topic, and the last line about it. */
    private final Map<String, Deque<String>> unsaid = new HashMap<>();
    private final Map<String, String> lastLine = new HashMap<>();
    /** Topics about the game that this power has words of its own for, once those were said. */
    private final Set<String> told = new HashSet<>();

    private Answer last;
    /** What a "yes" tells next, and what a "please" does. */
    private String offered;
    private String wanted;
    private long askedAt;
    /** A knock-knock joke: 1 = the power asked who is there, 2 = it asked "... who?". */
    private int knock;

    private double anger;
    private long angryAt;
    private boolean sulking;
    private int sorries;

    /** What the player wants to be called (null: their name). */
    private String nick;
    /** It knows their voice already. */
    private boolean voiced;

    /**
     * @param names    every power: its name in small letters, and how it is written
     * @param rarities every power: its name and its rarity, both in small letters
     * @param self     the power that talks, in small letters
     */
    Talk(Lines lines, Brain brain, Map<String, String> names, Map<String, String> rarities, String self) {
        this.lines = lines;
        this.brain = brain;
        this.names = names;
        this.rarities = rarities;
        this.self = self;
        this.rarity = rarities.getOrDefault(self, RANKS.get(0));
        this.rank = Math.max(0, RANKS.indexOf(rarity));
    }

    String nick() {
        return nick;
    }

    /** How it feels about the player: 0 = fine, 1 = annoyed, 2 = it doesn't talk to them. */
    int mood(long now) {
        cool(now);
        return sulking ? 2 : anger >= 1 ? 1 : 0;
    }

    // ------------------------------------------------------------------ answering

    /** True if a message must get its answer whatever else is going on: something serious, or someone sad or scared. */
    boolean serious(String raw, Facts facts) {
        if (foreign(raw)) return false;
        String topic = brain.listen(raw, self, facts.players().keySet(), facts.abilities()).topic();
        return topic != null && (SERIOUS.contains(topic) || topic.equals("sad") || topic.equals("scared"));
    }

    /**
     * How likely it is that something a player said aloud was meant for this power, from 0 to 1. People also talk to each other,
     * so without its name it only listens to what it understands well. This changes nothing in the conversation.
     * <p>
     * (try-chat.html has no microphone, so this is the one thing that is only here.)
     */
    double meant(String raw, Facts facts) {
        if (foreign(raw)) return 0;
        // it is waiting for an answer
        if (knock > 0) return 1;
        Brain.Heard heard = brain.listen(raw, self, facts.players().keySet(), facts.abilities());
        String topic = heard.topic();
        if (offered != null && topic != null && (AGREE.contains(topic) || topic.equals("no"))) return 1;
        if (wanted != null && heard.please()) return 1;
        if (called(raw) != null || sum(raw) != null) return 1;
        if (heard.slot() > 0 || heard.rivals().size() > 1) return 0.8;
        if (topic == null) return pick(raw, heard.question()) != null ? 0.6 : 0;
        return Math.min(SMALL.contains(topic) ? 0.3 : PLAYING.contains(topic) ? 0.6 : 1, heard.share());
    }

    /** What it says when it hears the player's voice for the first time (2.5.0), or null if it knows it already. */
    Answer voice() {
        if (voiced) return null;
        voiced = true;
        String line = next("voice");
        if (line == null) return null;
        // (what they talked about before goes on after this: "another one!" still means another joke)
        Answer before = last;
        Answer a = finish("voice", line, Map.of(), 0);
        last = before;
        return a;
    }

    /** The answer to a message (now = the time in milliseconds). */
    Answer answer(String raw, Facts facts, long now) {
        cool(now);
        if (foreign(raw)) return say("foreign");
        Brain.Heard heard = brain.listen(raw, self, facts.players().keySet(), facts.abilities());
        String topic = heard.topic();

        if (topic != null && SERIOUS.contains(topic)) {
            offered = null;
            wanted = null;
            knock = 0;
            return say(topic);
        }

        // a power that was insulted too often says nothing until it hears that they are sorry. But whoever is sad or scared
        // is never sent away
        if (sulking && !"sad".equals(topic) && !"scared".equals(topic)) {
            if (!"sorry".equals(topic)) return say("sulk");
            sorries++;
            if (sorries < SORRIES[rank]) return say(lines.has(rarity, "sorryno") ? "sorryno" : "sulk");
            calm();
            return say("forgive");
        }

        if (knock == 1) {
            knock = 2;
            return finish("knock", "{Who} who?", Map.of("who", cut(raw.replaceAll("[?!.\\s]+$", ""), 40)), 0);
        }
        if (knock == 2) {
            knock = 0;
            return say("punch");
        }

        // an answer to what the power asked last
        String was = offered;
        offered = null;
        if (was != null) {
            if (topic != null && AGREE.contains(topic)) return say(was);
            if ("no".equals(topic)) return say("no");
            // they talk about something else: the story starts from the beginning again next time
            if (was.equals("story") && !"story".equals(topic) && last != null && last.topic().equals("story")) again("story");
        }
        String favour = wanted;
        wanted = null;
        if (favour != null && heard.please()) return say(favour);

        String called = called(raw);
        if (called != null) {
            if (TITLES.contains(called.toLowerCase(Locale.ROOT))) return say("obey");
            nick = called;
            return say("callme", Map.of("name", called), 0);
        }
        String sum = sum(raw);
        if (sum != null) return sum.isEmpty() ? say("zero") : fact("maths", "maths", Map.of("answer", sum), 0);

        // one of its abilities by name, or by number
        int slot = heard.slot();
        if (slot > 0 && !"cooldown".equals(topic)) topic = "ability";
        else if ("ability".equals(topic)) slot = heard.number();
        else if ("ultimate".equals(topic)) {
            topic = "ability";
            slot = 3;
        }
        if ("ability".equals(topic) && slot == 0) topic = "abilities";

        // "who would win, Ember or Void?": the rarer one
        if (heard.rivals().size() > 1 && (topic == null || COMPARED.contains(topic))) {
            return fact("pick", "pick", Map.of("pick", rarest(heard.rivals())), 0);
        }
        // "who is stronger, you or Sam?" is about Sam, not about the powers
        if ("strongest".equals(topic) && heard.player() != null) topic = "target";
        // "pizza or burgers?", "who would win, a creeper or a zombie?": it picks one, unless it knows what the question is about
        if (topic == null || heard.score() < 28 && slot == 0 || topic.equals("strongest") && heard.power() == null) {
            String pick = pick(raw, heard.question());
            if (pick != null) return fact("pick", "pick", Map.of("pick", pick), 0);
        }
        if (topic == null) {
            // (only its name: a poke. Only a question mark: a question)
            return say(heard.empty() && !raw.matches("[?!.\\s]*\\?[?!.\\s]*") ? "poke" : heard.question() ? "huhq" : "huh");
        }

        if (topic.equals("repeat")) {
            if (last == null) return say("huhq");
            offered = was;
            return last;
        }
        if (topic.equals("more") && last != null && AGAIN.contains(last.topic())) topic = last.topic();
        if (topic.equals("knock")) knock = 1;
        feel(topic, facts, now);

        if (FAVOURS.contains(topic) && !heard.please() && facts.moods() && lines.has(rarity, "askplease")
                && now - askedAt > 180_000L && chance(0.4)) {
            askedAt = now;
            wanted = topic;
            return say("askplease");
        }
        if (topic.equals("power")) return heard.power() == null ? say("huhq") : other(heard.power());
        if (topic.equals("versus")) {
            return heard.power() == null ? say("strong") : say("versus", Map.of("other", names.getOrDefault(heard.power(), "?")), 0);
        }
        if (topic.equals("target")) {
            String name = heard.player() == null ? null : facts.players().get(heard.player());
            return name == null ? say("huhq") : say("target", Map.of("target", name), 0);
        }
        if (FACTS.contains(topic)) {
            Map<String, String> words = topic.equals("dice")
                    ? Map.of("dice", String.valueOf(ThreadLocalRandom.current().nextInt(1, 7))) : Map.of();
            return fact(topic, facts.now(topic, slot), words, slot);
        }
        return say(topic);
    }

    /** /chat <power> without a message. */
    Answer poke(long now) {
        cool(now);
        return say(sulking ? "sulk" : "poke");
    }

    /** What a power says to somebody who carries another one ({own}). */
    Answer stranger() {
        return say("notyours");
    }

    /**
     * Its first words to a player who has just got it, to be said one after another (first-words.js): what its rarity thinks
     * of that, a word about the power they had before, and something of its own.
     *
     * @param before the power they had before, in small letters, or null
     * @param heard  the first words this player knows already, from any power: they only come again when there are no others
     */
    List<Answer> meet(String before, Set<String> heard) {
        calm();
        wanted = null;
        knock = 0;
        List<String> all = new ArrayList<>();
        all.add(fresh(rarity, "meet", heard));
        Map<String, String> words = Map.of();
        if (before != null && names.containsKey(before)) {
            int its = RANKS.indexOf(rarities.getOrDefault(before, rarity));
            words = Map.of("other", names.get(before), "otherrarity", label(rarities.get(before)));
            all.add(fresh(rarity, its > rank ? "meetmore" : its < rank ? "meetless" : "meetequal", heard));
        }
        all.add(fresh(self, "meet", heard));
        List<Answer> out = new ArrayList<>();
        for (String line : all) {
            if (line == null) continue;
            for (String part : line.split(" // ")) {
                offered = null;
                out.add(finish("meet", part, words, 0));
            }
        }
        return out;
    }

    /** One of the lines a section has about a topic, if possible one that isn't in heard yet. Null if it has none. */
    private String fresh(String section, String topic, Set<String> heard) {
        List<String> some = lines.get(section, topic);
        if (some.isEmpty()) return null;
        List<String> left = new ArrayList<>(some);
        left.removeAll(heard);
        if (left.isEmpty()) {
            some.forEach(heard::remove);
            left.addAll(some);
        }
        String line = left.get(ThreadLocalRandom.current().nextInt(left.size()));
        heard.add(line);
        return line;
    }

    /** What it thinks of another power: its own words about it first, then how its rarity talks about higher and lower ones. */
    private Answer other(String power) {
        Map<String, String> words = Map.of("other", names.getOrDefault(power, "?"), "otherrarity", label(rarities.get(power)));
        String about = "about-" + power;
        if (lines.has(self, about) && told.add(about)) return finish("power", next(about), words, 0);
        int its = RANKS.indexOf(rarities.getOrDefault(power, rarity));
        String key = its > rank ? "above" : its < rank ? "below" : "equal";
        if (!lines.has(rarity, key) || chance(0.2)) key = "power";
        String line = next(key);
        return line == null ? say("huh") : finish("power", line, words, 0);
    }

    /**
     * Something about the game. A power with words of its own about it says those first, once; then come the facts, often with
     * an opening in the tone of its rarity.
     */
    private Answer fact(String topic, String key, Map<String, String> words, int slot) {
        if (lines.has(self, topic) && told.add(topic)) return finish(topic, next(topic), words, slot);
        String line = next(key);
        if (line == null) return say("huhq");
        // (never while they are nearly dead: that line has to be short)
        if (!key.equals("healthlow") && chance(0.6)) {
            String open = next("open");
            if (open != null) line = open + " " + line;
        }
        return finish(topic, line, words, slot);
    }

    private Answer say(String topic) {
        return say(topic, Map.of(), 0);
    }

    private Answer say(String topic, Map<String, String> words, int slot) {
        String line = next(topic);
        if (line == null) line = next("huh");
        return finish(topic, line == null ? "..." : line, words, slot);
    }

    /** Fills in the power's own words and remembers the answer. */
    private Answer finish(String topic, String line, Map<String, String> words, int slot) {
        Matcher m = OFFER.matcher(line);
        if (m.find()) {
            offered = m.group(1);
            line = line.substring(0, m.start());
        }
        // its own words are filled in here: they may have *stars*, unlike anything a player typed
        StringBuilder out = new StringBuilder();
        Matcher blank = BLANK.matcher(line);
        while (blank.find()) {
            String key = blank.group(1);
            String low = key.toLowerCase(Locale.ROOT);
            String fill = blank.group();
            if (OWN.containsKey(low)) {
                List<String> some = lines.get(self, low);
                fill = some.isEmpty() ? OWN.get(low) : some.get(ThreadLocalRandom.current().nextInt(some.size()));
                if (!key.equals(low)) fill = capital(fill);
            }
            blank.appendReplacement(out, Matcher.quoteReplacement(fill));
        }
        blank.appendTail(out);
        last = new Answer(topic, out.toString(), words, slot, offered != null);
        return last;
    }

    /**
     * The next line about a topic: the power's own ones first, then its rarity's, then everyone's (in any order, but a story in
     * the right one). Null if nobody has anything to say about it.
     */
    private String next(String topic) {
        Deque<String> left = unsaid.get(topic);
        if (left == null || left.isEmpty()) {
            left = new ArrayDeque<>();
            for (String section : List.of(self, rarity, "all")) {
                List<String> some = new ArrayList<>(lines.get(section, topic));
                if (!topic.equals("story")) Collections.shuffle(some);
                left.addAll(some);
            }
            if (left.isEmpty()) return null;
            // all of them were used: not the last one twice in a row
            if (left.size() > 1 && left.peekFirst().equals(lastLine.get(topic))) left.addLast(left.pollFirst());
            unsaid.put(topic, left);
        }
        String line = left.pollFirst();
        lastLine.put(topic, line);
        return line;
    }

    /** The last line about a topic comes next again. */
    private void again(String topic) {
        Deque<String> left = unsaid.get(topic);
        String line = lastLine.get(topic);
        if (left != null && line != null) left.addFirst(line);
    }

    // ------------------------------------------------------------------ feelings

    /** Rude messages make it angry, kind ones calm it. It never matters in a fight: an angry power fights just as hard. */
    private void feel(String topic, Facts facts, long now) {
        if (!facts.moods()) {
            calm();
        } else if (topic.equals("insult") || topic.equals("quiet")) {
            anger += topic.equals("insult") ? 1 : 0.5;
            angryAt = now;
            if (anger >= PATIENCE[rank]) {
                sulking = true;
                sorries = 0;
            }
        } else if (topic.equals("sorry")) {
            anger = 0;
        } else if (KIND.contains(topic)) {
            anger = Math.max(0, anger - 1);
        }
    }

    /** Time heals: after 10 minutes nobody is angry anymore. */
    private void cool(long now) {
        if (anger > 0 && now - angryAt > CALM_AFTER) calm();
    }

    private void calm() {
        anger = 0;
        sorries = 0;
        sulking = false;
    }

    // ------------------------------------------------------------------ what no list of messages can know

    /** True if a message has letters, but hardly any that it can read. */
    private static boolean foreign(String raw) {
        int letters = 0;
        int latin = 0;
        String text = Normalizer.normalize(raw, Normalizer.Form.NFD);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isLetter(c)) continue;
            letters++;
            if (c < 0x250) latin++;
        }
        return letters > 0 && latin * 2 < letters;
    }

    /** The name in "call me Sam" or "my name is Sam", or null. */
    private static String called(String raw) {
        Matcher m = CALL.matcher(raw);
        if (!m.find()) return null;
        String name = m.group(3);
        if (name.length() < 2 || name.length() > 16 || NO_NAMES.contains(name.toLowerCase(Locale.ROOT))) return null;
        if (m.group(2).equalsIgnoreCase("call me")) {
            String[] before = m.group(1).toLowerCase(Locale.ROOT).replace('\u2019', '\'').replaceAll("[^a-z']+", " ").trim().split(" ");
            String one = before[before.length - 1];
            String two = before.length > 1 ? before[before.length - 2] : "";
            if (NOT_CALLING.contains(one) || one.equals("you") && !CALLING.contains(two)) return null;
        }
        return capital(name);
    }

    /** What a sum like "5 + 3" makes, "" for one that divides by zero, or null if the message isn't a sum. */
    private static String sum(String raw) {
        Matcher m = SUM.matcher(raw.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return null;
        double a = Double.parseDouble(m.group(1));
        double b = Double.parseDouble(m.group(3));
        double sum;
        switch (m.group(2)) {
            case "+", "plus" -> sum = a + b;
            case "-", "minus" -> sum = a - b;
            case "/", "\u00f7", "divided by" -> {
                if (b == 0) return "";
                sum = a / b;
            }
            default -> sum = a * b;
        }
        BigDecimal round = BigDecimal.valueOf(sum).setScale(2, RoundingMode.HALF_UP);
        return round.signum() == 0 ? "0" : round.stripTrailingZeros().toPlainString();
    }

    /** One of the things in "pizza, pasta or burgers?", or null if the message isn't such a question. */
    private static String pick(String raw, boolean question) {
        String text = raw.replaceAll("[?!.\\s]+$", "");
        int or = text.toLowerCase(Locale.ROOT).lastIndexOf(" or ");
        if (or < 1 || or + 4 >= text.length()) return null;
        String before = text.substring(0, or);
        String left = LEAD.matcher(before).replaceFirst("");
        // (without a question mark only when it is nothing but the choice: "truth or dare")
        if (!question && left.equals(before) && text.split("\\s+").length > 5) return null;
        List<String> all = new ArrayList<>(Arrays.asList(left.split(",")));
        all.add(text.substring(or + 4));
        all.replaceAll(String::trim);
        all.removeIf(String::isEmpty);
        if (all.size() < 2) return null;
        for (String one : all) {
            if (one.length() > 40 || one.split("\\s+").length > 6 || PEOPLE.contains(one.toLowerCase(Locale.ROOT))) return null;
        }
        return capital(all.get(ThreadLocalRandom.current().nextInt(all.size())));
    }

    /** The rarest of these powers, as its name is written (one of them if several are). */
    private String rarest(List<String> powers) {
        List<String> all = new ArrayList<>(powers);
        Collections.shuffle(all);
        String best = all.get(0);
        for (String one : all) {
            if (RANKS.indexOf(rarities.get(one)) > RANKS.indexOf(rarities.get(best))) best = one;
        }
        return names.getOrDefault(best, "?");
    }

    // ------------------------------------------------------------------ small things

    private static boolean chance(double share) {
        return ThreadLocalRandom.current().nextDouble() < share;
    }

    static String capital(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String cut(String text, int most) {
        String t = text.trim();
        return t.length() <= most ? t : t.substring(0, most).trim() + "...";
    }

    /** "voidborn" -> "VoidBorn", "epic" -> "Epic". */
    private static String label(String rarity) {
        if (rarity == null) return "?";
        return rarity.equals("voidborn") ? "VoidBorn" : capital(rarity);
    }
}
