package com.mythicpowers.chat;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds out what a message to a power is about (2.3.0, /chat). It is no AI: it knows the messages in words.js, forgives typos
 * and short forms (hru, thx, hiii), and picks the topic whose words fit best. Everything happens on the server itself, for
 * free, and nothing anyone writes is sent anywhere.
 * <p>
 * It knows nothing about Minecraft, so that chat/try-chat.html can do exactly the same in a browser. Whoever changes one of
 * them has to change the other one too.
 */
final class Brain {

    /**
     * What a message is about.
     *
     * @param topic    a topic of words.js, or null for nothing it knows
     * @param score    how well the words fit (a word that fits gives 10 and its letters)
     * @param power    another power that is named, in small letters, or null
     * @param rivals   other powers that are compared with each other, not with this one ("ember or void?"), else empty
     * @param player   another player who is named, in small letters, or null
     * @param number   1, 2 or 3 if the message has one of them (or "first"...), else 0
     * @param slot     which of the power's abilities is named, or 0
     * @param please   it asks nicely
     * @param question it is a question
     * @param empty    nothing is left to understand (only the power's name, or no words at all)
     * @param share    how much of the message the topic explains, from 0 to 1: all of "tell me a joke", but little of "wait he
     *                 told me a joke about that yesterday" (2.5.0: see Talk.meant)
     */
    record Heard(String topic, int score, String power, List<String> rivals, String player, int number, int slot, boolean please,
                 boolean question, boolean empty, double share) {}

    /** One word of a message to look for: any of these, maybe at the start or the end. Without words it is a gap. */
    private record Piece(List<String> any, boolean start, boolean end) {}

    private record Rule(String topic, boolean always, List<Piece> pieces) {}

    /** How many words fit into a gap (*). */
    private static final int GAP = 3;
    /** Doesn't fit. */
    private static final int NO = -1_000_000;

    private static final Map<String, Integer> NUMBERS = Map.ofEntries(
            Map.entry("1", 1), Map.entry("one", 1), Map.entry("first", 1), Map.entry("1st", 1),
            Map.entry("2", 2), Map.entry("two", 2), Map.entry("second", 2), Map.entry("2nd", 2),
            Map.entry("3", 3), Map.entry("three", 3), Map.entry("third", 3), Map.entry("3rd", 3));

    /** A message that begins with one of these is a question, with or without a question mark. */
    private static final Set<String> ASKING = Set.of("who", "whos", "what", "whats", "why", "when", "whens", "where", "wheres",
            "how", "hows", "which", "do", "does", "did", "is", "are", "am", "can", "could", "will", "would", "should", "have", "has");
    /** With one of these, two names are a comparison. */
    private static final Set<String> COMPARING = Set.of("or", "vs", "versus", "than", "better", "stronger", "cooler", "faster",
            "scarier", "best", "strongest", "win", "wins", "beat", "beats");

    private final List<Rule> rules = new ArrayList<>();
    /** "u" -> "you": one word that means another one. */
    private final Map<String, String> meant = new HashMap<>();
    /** "you are" -> "your": two or three words that become one. */
    private final Map<String, String> joined = new HashMap<>();
    /** Words that are left out. */
    private final Set<String> dropped = new HashSet<>();
    /** Every word it knows (in a fixed order, so that typos always become the same word), and beginnings of words. */
    private final Set<String> known = new LinkedHashSet<>();
    private final List<String> beginnings = new ArrayList<>();
    private final Set<String> powers;

    /** @param powers the names of all powers, in small letters */
    Brain(Lines lines, Collection<String> powers) {
        this.powers = Set.copyOf(powers);
        for (Map.Entry<String, List<String>> en : lines.section("words").entrySet()) {
            boolean always = en.getKey().startsWith("!");
            String topic = always ? en.getKey().substring(1) : en.getKey();
            for (String entry : en.getValue()) rules.add(new Rule(topic, always, pieces(entry)));
        }
        for (Map.Entry<String, List<String>> en : lines.section("short").entrySet()) {
            String word = en.getKey();
            for (String entry : en.getValue()) {
                known.addAll(Arrays.asList(entry.split(" ")));
                if (word.equals("drop")) dropped.add(entry);
                else if (word.equals("known")) continue;
                else if (entry.indexOf(' ') >= 0) joined.put(entry, word);
                else meant.put(entry, word);
            }
            if (!word.equals("drop") && !word.equals("known")) known.add(word);
        }
        known.addAll(List.of("1", "one", "first", "2", "two", "second", "3", "three", "third"));
        known.addAll(powers);
    }

    private List<Piece> pieces(String entry) {
        List<Piece> out = new ArrayList<>();
        for (String part : entry.split(" ")) {
            if (part.equals("*")) {
                out.add(new Piece(List.of(), false, false));
                continue;
            }
            boolean start = part.startsWith("^");
            boolean end = part.endsWith("$");
            String word = part.substring(start ? 1 : 0, part.length() - (end ? 1 : 0));
            List<String> any = List.of(word.split("/"));
            for (String w : any) {
                if (w.startsWith("<")) continue;
                if (w.endsWith("~")) beginnings.add(w.substring(0, w.length() - 1));
                else known.add(w);
            }
            out.add(new Piece(any, start, end));
        }
        return out;
    }

    // ------------------------------------------------------------------ listening

    /**
     * What a message is about.
     *
     * @param self      the name of the power it was written to, in small letters
     * @param players   the names of the other players online, in small letters
     * @param abilities the names of the power's three abilities
     */
    Heard listen(String raw, String self, Collection<String> players, List<String> abilities) {
        List<String> said = words(raw, players);
        int slot = 0;
        for (int i = 0; i < abilities.size() && slot == 0; i++) {
            List<String> name = words(abilities.get(i), List.of());
            if (!name.isEmpty() && Collections.indexOfSubList(said, name) >= 0) slot = i + 1;
        }
        List<String> kept = new ArrayList<>(said);
        kept.removeAll(dropped);
        if (kept.isEmpty()) kept = said;

        String power = null;
        String player = null;
        int number = 0;
        for (String w : kept) {
            if (power == null && powers.contains(w) && !w.equals(self)) power = w;
            if (player == null && w.startsWith("@")) player = w.substring(1);
            if (number == 0) number = NUMBERS.getOrDefault(w, 0);
        }
        List<String> rivals = new ArrayList<>();
        String others = (" " + String.join(" ", kept) + " ").replace(" do you think ", " ");
        if (!kept.contains(self) && !others.contains(" you ") && !others.contains(" your ")
                && kept.stream().anyMatch(COMPARING::contains)) {
            for (String w : kept) if (powers.contains(w) && !rivals.contains(w)) rivals.add(w);
        }

        // its own name: "ember how are you" is the message without it, in "is void better than ember" it means "you", and in
        // "ember is cool" "you are" (your)
        List<List<String>> ways = new ArrayList<>();
        if (kept.contains(self)) {
            List<String> without = new ArrayList<>(kept);
            without.removeIf(self::equals);
            ways.add(without);
            for (String as : List.of("you", "your")) {
                List<String> way = new ArrayList<>(kept);
                way.replaceAll(w -> w.equals(self) ? as : w);
                ways.add(way);
            }
        } else {
            ways.add(kept);
        }
        List<String> first = null;
        String topic = null;
        int best = 0;
        double share = 0;
        for (List<String> way : ways) {
            List<String> words = join(way);
            if (first == null) first = words;
            // (what it would score if every word fitted)
            int all = 0;
            for (String w : words) all += 10 + w.length();
            for (Rule rule : rules) {
                int score = fits(rule, words);
                if (score > best) {
                    best = score;
                    topic = rule.topic();
                    share = Math.min(1, (double) score / all);
                }
            }
        }
        boolean question = raw.indexOf('?') >= 0 || !first.isEmpty() && ASKING.contains(first.get(0));
        // (only its name: that is a call, whatever "you" alone could mean)
        return new Heard(first.isEmpty() ? null : topic, best, power, rivals, player, number, slot, kept.contains("please"),
                question, first.isEmpty(), share);
    }

    // ------------------------------------------------------------------ words

    /** The words of a message in the form the rules know: small letters, no marks, no typos, "u" as "you", players as "@name". */
    private List<String> words(String raw, Collection<String> players) {
        String text = Normalizer.normalize(raw.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("[\\u0300-\\u036f]", "")
                .replace("<3", " ily ").replace("\u2764", " ily ").replace("\ud83d\ude02", " lol ").replace("\ud83e\udd23", " lol ")
                .replaceAll("(^|\\s)[:;=]-?[)d]+(?=\\s|$)", " lol ").replaceAll("[:=]'?-?\\(+", " im sad ");
        List<String> out = new ArrayList<>();
        for (String chunk : text.split("\\s+")) {
            // ("steve's" is steve)
            String name = bare(chunk).replaceAll("['\u2019]s$", "");
            if (!name.isEmpty() && players.contains(name) && !known(name)) {
                out.add("@" + name);
                continue;
            }
            for (String w : chunk.replaceAll("['\u2019`\u00b4]", "").split("[^a-z0-9]+")) {
                if (!w.isEmpty()) out.add(meaning(w));
            }
        }
        return out;
    }

    /** A player's name without what doesn't belong to it: marks around it, and the dot in front of Bedrock players' names. */
    static String bare(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("^[^a-z0-9_]+|[^a-z0-9_]+$", "");
    }

    private boolean known(String w) {
        if (known.contains(w)) return true;
        for (String start : beginnings) if (w.startsWith(start)) return true;
        return false;
    }

    /** The word somebody meant: "heyyy" is hey, "u" is you, "wierd" is weird. A word nobody knows stays as it is. */
    private String meaning(String w) {
        String two = w.replaceAll("([a-z])\\1{2,}", "$1$1");
        String one = w.replaceAll("([a-z])\\1+", "$1");
        String is = known(w) ? w : known(two) ? two : known(one) ? one : near(two);
        return meant.getOrDefault(is, is);
    }

    /** A known word that is only a typo away: two letters the wrong way round, or in a long word one letter wrong. */
    private String near(String w) {
        if (w.length() < 4) return w;
        for (int i = 0; i + 1 < w.length(); i++) {
            String x = w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2);
            if (known.contains(x)) return x;
        }
        if (w.length() < 6) return w;
        for (String x : known) {
            if (x.length() >= 5 && x.charAt(0) == w.charAt(0) && oneLetter(w, x)) return x;
        }
        return w;
    }

    /** True if a word is this name, or the name with a small typo in it ("embre", "embers"). */
    static boolean typo(String word, String name) {
        if (word.equals(name)) return true;
        if (word.length() < 4 || word.charAt(0) != name.charAt(0)) return false;
        for (int i = 0; i + 1 < word.length(); i++) {
            if (name.equals(word.substring(0, i) + word.charAt(i + 1) + word.charAt(i) + word.substring(i + 2))) return true;
        }
        return name.length() >= 5 && oneLetter(word, name);
    }

    /** True if a becomes b by adding, taking away or changing one letter. */
    private static boolean oneLetter(String a, String b) {
        int longer = Math.max(a.length(), b.length());
        int shorter = Math.min(a.length(), b.length());
        if (longer - shorter > 1) return false;
        int front = 0;
        while (front < shorter && a.charAt(front) == b.charAt(front)) front++;
        int back = 0;
        while (back < shorter - front && a.charAt(a.length() - 1 - back) == b.charAt(b.length() - 1 - back)) back++;
        return front + back >= longer - 1;
    }

    /** "you are" -> "your", "what is" -> "whats"... */
    private List<String> join(List<String> words) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < words.size()) {
            String one = words.get(i);
            int used = 1;
            for (int n = 3; n >= 2; n--) {
                if (i + n > words.size()) continue;
                String together = joined.get(String.join(" ", words.subList(i, i + n)));
                if (together == null) continue;
                one = together;
                used = n;
                break;
            }
            out.add(one);
            i += used;
        }
        return out;
    }

    // ------------------------------------------------------------------ rules

    /** How well a rule fits somewhere in the message (0 or less = not at all). */
    private int fits(Rule rule, List<String> words) {
        int best = NO;
        int last = rule.pieces().get(0).start() ? 0 : words.size() - 1;
        for (int from = 0; from <= last; from++) best = Math.max(best, fits(rule.pieces(), 0, words, from));
        return best > 0 && rule.always() ? best + 1000 : best;
    }

    private int fits(List<Piece> pieces, int i, List<String> words, int at) {
        if (i == pieces.size()) return 0;
        Piece piece = pieces.get(i);
        if (piece.any().isEmpty()) {
            int best = NO;
            for (int skip = 0; skip <= GAP; skip++) best = Math.max(best, fits(pieces, i + 1, words, at + skip) - skip);
            return best;
        }
        if (at >= words.size() || piece.start() && at > 0 || piece.end() && at < words.size() - 1) return NO;
        int score = 0;
        for (String w : piece.any()) score = Math.max(score, fits(w, words.get(at)));
        if (score == 0) return NO;
        int rest = fits(pieces, i + 1, words, at + 1);
        return rest < 0 ? NO : score + rest + (piece.start() ? 1 : 0) + (piece.end() ? 1 : 0);
    }

    private int fits(String wanted, String word) {
        switch (wanted) {
            case "<power>":
                return powers.contains(word) ? 30 : 0;
            case "<player>":
                return word.startsWith("@") ? 16 : 0;
            case "<number>":
                return NUMBERS.containsKey(word) ? 14 : 0;
            default:
                if (!wanted.endsWith("~")) return wanted.equals(word) ? 10 + word.length() : 0;
                return word.startsWith(wanted.substring(0, wanted.length() - 1)) ? 9 + wanted.length() : 0;
        }
    }
}
