package com.mythicpowers.chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Is something a player said or wrote meant for their power (2.5.0)? It is if the power's name is in front of it: "Void, who
 * are you?". But "Void is broken" is about it, and only for the others.
 * <p>
 * Written names are easy. Spoken ones are not: whatever turns speech into text (Vosk) only writes words it knows, and it
 * doesn't know Fenrir, so "Fenrir, who are you?" can arrive as "fen rear who are you". What every name is misheard as is in
 * words.js (== calls), and long names are also found if other words sound the same. Like Brain this class knows nothing about
 * Minecraft.
 */
final class Calls {

    /**
     * Somebody said the power's name.
     *
     * @param rest  what they said, without the name if they called it, or "" if that was all
     * @param needs 0 = they called it. Else it could have been something different, and it was only meant for the power if the
     *              power understands the rest at least that well (Talk.meant, 0 to 1)
     */
    record Call(String rest, double needs) {
        boolean sure() {
            return needs == 0;
        }
    }

    /** It was only something that sounds like the name. */
    private static final double SOUNDS_LIKE = 0.5;
    /** They were talking about it. */
    private static final double ABOUT_IT = 0.7;

    /** How well some words fit the name: they are it, it is known to be misheard like that, and less than 1 = they sound the same. */
    private static final double EXACT = 3;
    private static final double LISTED = 2;

    /** What the names of the powers are misheard as (words.js). */
    private final Lines lines;

    /** What people say in front of a name: "hey void", "okay so void", "good morning void". */
    private static final Set<String> BEFORE = Set.of("hey", "hi", "hello", "ok", "okay", "yo", "oh", "ah", "so", "well", "um", "uh",
            "hm", "hmm", "please", "listen", "dear", "the", "a", "and", "but", "now", "alright", "right", "yes", "yeah", "no", "good",
            "morning", "afternoon", "evening", "night", "thanks", "thank", "you", "sorry", "bye", "goodbye");
    /** The ones of them that mean nothing: they don't belong to the message. */
    private static final Set<String> NOTHING = Set.of("oh", "ah", "so", "well", "um", "uh", "hm", "hmm", "the", "a", "and", "but",
            "now", "alright", "right", "ok", "okay", "listen", "dear");
    /** "hey power" works for all of them, but "the power" and "no power" are something else. */
    private static final Set<String> GREETING = Set.of("hey", "hi", "hello", "yo", "ok", "okay", "listen", "dear", "morning", "night");
    /** So many of them can come before the name. */
    private static final int MOST_BEFORE = 3;
    /** So many words can be one name: "leave i a than". */
    private static final int PARTS = 4;
    /** In a sentence of up to this many words the name can also be the last one: "who are you, Void?" */
    private static final int SHORT = 10;

    /** After the name: "void is broken", "void users", "void or ember". That is about it, not to it... */
    private static final Set<String> ABOUT = Set.of("is", "isn't", "was", "wasn't", "has", "had", "got", "vs", "versus", "or", "and",
            "main", "mains", "user", "users", "player", "players", "power", "powers", "guy", "guys", "looks", "sucks", "needs");
    /** ...unless one of these comes next: "void, is it raining?" */
    private static final Set<String> ASKS = Set.of("it", "this", "that", "he", "she", "there", "they", "we", "your", "anyone", "anybody",
            "someone", "somebody");

    /** Somebody who only says some of these has said nothing (or the program took a noise for a word). */
    private static final Set<String> NOISE = Set.of("the", "a", "an", "huh", "uh", "um", "hm", "hmm", "mm", "mhm", "oh", "ah", "eh", "i",
            "and", "but", "it", "he", "she", "to", "of", "in", "is", "so", "well");

    /** Two sounds that are easily taken for each other (see sound). */
    private static final Set<String> NEAR = Set.of("bp", "bv", "bf", "pf", "fv", "dt", "Tt", "Td", "Tf", "Ts", "gk", "gj", "Ss", "CS",
            "Cj", "Sj", "js", "Ck", "mn", "lr", "lw", "rw");

    private static final Pattern SILENT = Pattern.compile("(?<!^)h|gh");
    private static final Pattern VOWELS = Pattern.compile("[aeiouy]+");
    private static final Pattern TWICE = Pattern.compile("(.)\\1+");

    Calls(Lines lines) {
        this.lines = lines;
    }

    // ------------------------------------------------------------------ said aloud

    /**
     * Finds the power's name in something that was said, or null.
     *
     * @param said the words as they were heard: small letters, no marks
     * @param name the power's name in small letters
     */
    Call spoken(String said, String name) {
        List<String> words = new ArrayList<>(Arrays.asList(said.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9']+", " ").trim().split(" ")));
        words.removeIf(String::isEmpty);
        String sound = sound(name);
        int before = 0;
        while (before < MOST_BEFORE && before < words.size() && BEFORE.contains(words.get(before))) before++;
        double best = 0;
        int from = 0;
        int to = 0;
        for (int start = 0; start <= before; start++) {
            for (int end = start + 1; end <= Math.min(words.size(), start + PARTS); end++) {
                double fit = fits(words.subList(start, end), name, sound);
                // (the longer one of two that fit as well: "puppet here", not only "puppet")
                if (fit > best || fit == best && fit > 0 && start == from) {
                    best = fit;
                    from = start;
                    to = end;
                }
            }
        }
        if (best > 0) {
            List<String> rest = greeting(words, from);
            List<String> after = words.subList(to, words.size());
            boolean about = best >= EXACT && about(after);
            if (about) rest.add(name);
            rest.addAll(after);
            // ("the void" is a place, too)
            boolean thing = from > 0 && (words.get(from - 1).equals("the") || words.get(from - 1).equals("a"));
            return new Call(String.join(" ", rest), best < EXACT ? SOUNDS_LIKE : about || thing ? ABOUT_IT : 0);
        }
        if (before < words.size() && words.get(before).equals("power") && (before == 0 || GREETING.contains(words.get(before - 1)))) {
            List<String> rest = greeting(words, before);
            rest.addAll(words.subList(before + 1, words.size()));
            return new Call(String.join(" ", rest), before > 0 ? 0 : SOUNDS_LIKE);
        }
        if (words.size() <= SHORT) {
            for (int start = Math.max(1, words.size() - PARTS); start < words.size(); start++) {
                if (fits(words.subList(start, words.size()), name, sound) < EXACT) continue;
                return new Call(String.join(" ", words.subList(0, start)) + " " + name, ABOUT_IT);
            }
        }
        return null;
    }

    /** What stands in front of the name, without everything that means nothing: "oh hello void" is "hello". */
    private static List<String> greeting(List<String> words, int name) {
        List<String> out = new ArrayList<>(words.subList(0, name));
        out.removeIf(NOTHING::contains);
        return out;
    }

    /** True if what comes after the name makes it a sentence about the power. */
    private static boolean about(List<String> after) {
        return !after.isEmpty() && ABOUT.contains(after.get(0)) && (after.size() < 2 || !ASKS.contains(after.get(1)));
    }

    /** True if nothing in this means anything. */
    static boolean noise(String said) {
        for (String word : said.split(" ")) if (!NOISE.contains(word)) return false;
        return true;
    }

    /** How well these words fit the name (0 = they are something else). */
    private double fits(List<String> words, String name, String sound) {
        String together = String.join("", words).replace("'", "");
        if (together.equals(name)) return EXACT;
        if (lines.get("calls", name).contains(String.join(" ", words))) return LISTED;
        // (short names sound like far too many other words: "void" and "bad", "volt" and "fell")
        int hard = VOWELS.matcher(sound).replaceAll("").length();
        if (hard < 4 || together.length() < 4) return 0;
        double most = hard == 4 ? 0.3 : hard == 5 ? 0.45 : 0.9;
        double apart = apart(sound(together), sound);
        return apart <= most ? 1 - apart : 0;
    }

    /**
     * How a word sounds, very roughly: "cipher" and "sypher" are the same. All vowels are one letter, because those get
     * misheard most, and C, S and T stand for the sounds in "chin", "shin" and "thin".
     */
    static String sound(String word) {
        String w = word.replaceAll("[^a-z]", "");
        if (w.startsWith("wr") || w.startsWith("kn") || w.startsWith("gn") || w.startsWith("ps")) w = w.substring(1);
        w = w.replace("ph", "f").replace("tch", "C").replace("ch", "C").replace("sh", "S").replace("th", "T").replace("ck", "k")
                .replace("dj", "j").replace("dg", "j").replace("qu", "k").replace("q", "k").replace("x", "ks")
                .replace("ce", "se").replace("ci", "si").replace("cy", "sy").replace("c", "k").replace("z", "s");
        w = SILENT.matcher(w).replaceAll("");
        return TWICE.matcher(VOWELS.matcher(w).replaceAll("a")).replaceAll("$1");
    }

    /** How far apart two sounds are: every letter that is different costs 1, less if the two are easily mixed up. */
    private static double apart(String a, String b) {
        double[] row = new double[b.length() + 1];
        for (int j = 1; j <= b.length(); j++) row[j] = row[j - 1] + weight(b.charAt(j - 1));
        for (int i = 1; i <= a.length(); i++) {
            double[] next = new double[b.length() + 1];
            char x = a.charAt(i - 1);
            next[0] = row[0] + weight(x);
            for (int j = 1; j <= b.length(); j++) {
                char y = b.charAt(j - 1);
                double other = x == y ? 0 : NEAR.contains("" + x + y) || NEAR.contains("" + y + x) ? 0.4 : 1.3;
                next[j] = Math.min(Math.min(next[j - 1] + weight(y), row[j] + weight(x)), row[j - 1] + other);
            }
            row = next;
        }
        return row[b.length()];
    }

    /** What it costs when a sound is missing: a vowel is easily missed. */
    private static double weight(char sound) {
        return sound == 'a' ? 0.25 : sound == 'w' ? 0.6 : 1;
    }

    // ------------------------------------------------------------------ written

    private static final Pattern WRITTEN = Pattern.compile("^(?:(hey|hi|hello|heya|hiya|yo|sup|dear|good (?:morning|afternoon|evening|night)|gn|"
                    + "bye|goodbye|thanks|thank you|thx|ty|sorry|please|pls)\\s*,?\\s+)?(@)?([\\p{L}\\p{N}_]+)\\s*([,:;!?.]*)\\s*(.*)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);
    private static final Pattern SMILEY = Pattern.compile("[^\\p{L}\\p{N}]*[DPpOo03xX]?[^\\p{L}\\p{N}]*");

    /**
     * What a player wrote to their power in the normal chat, without its name, or null if the message is for everybody. It is
     * for the power if it starts with "void," or "void:", with "@void", or with "hey void" (or another greeting).
     *
     * @param name the power's name in small letters
     */
    static String written(String text, String name) {
        Matcher m = WRITTEN.matcher(text.trim());
        if (!m.matches() || !Brain.typo(m.group(3).toLowerCase(Locale.ROOT), name)) return null;
        String greeting = m.group(1);
        String rest = m.group(5).trim();
        boolean at = m.group(2) != null;
        boolean mark = !m.group(4).isEmpty() && ",:;".indexOf(m.group(4).charAt(0)) >= 0;
        if (!at && !mark) {
            // ("hey void is broken": everybody should see that)
            if (greeting == null || about(Arrays.asList(rest.toLowerCase(Locale.ROOT).replace('\u2019', '\'').split("[^\\p{L}']+")))) return null;
        }
        // ("void :)" is no message to anybody)
        if (!at && greeting == null && SMILEY.matcher(rest).matches() && !rest.isEmpty()) return null;
        return greeting == null ? rest : (greeting + " " + rest).trim();
    }

    // ------------------------------------------------------------------ from speech to writing

    private static final Pattern SUM = Pattern.compile("\\b(plus|minus|times|divided by|multiplied by)\\b");
    private static final Map<String, Integer> NUMBERS = Map.ofEntries(Map.entry("zero", 0), Map.entry("one", 1), Map.entry("two", 2),
            Map.entry("three", 3), Map.entry("four", 4), Map.entry("five", 5), Map.entry("six", 6), Map.entry("seven", 7), Map.entry("eight", 8),
            Map.entry("nine", 9), Map.entry("ten", 10), Map.entry("eleven", 11), Map.entry("twelve", 12), Map.entry("thirteen", 13),
            Map.entry("fourteen", 14), Map.entry("fifteen", 15), Map.entry("sixteen", 16), Map.entry("seventeen", 17), Map.entry("eighteen", 18),
            Map.entry("nineteen", 19), Map.entry("twenty", 20), Map.entry("thirty", 30), Map.entry("forty", 40), Map.entry("fifty", 50),
            Map.entry("sixty", 60), Map.entry("seventy", 70), Map.entry("eighty", 80), Map.entry("ninety", 90));

    /** A sum the way somebody would write it: "what's five plus twenty one" becomes "what's 5 plus 21". Nothing else changes. */
    static String sums(String said) {
        if (!SUM.matcher(said).find()) return said;
        List<String> out = new ArrayList<>();
        long whole = 0;
        long part = 0;
        boolean number = false;
        String[] words = said.split(" ");
        for (int i = 0; i <= words.length; i++) {
            String word = i < words.length ? words[i] : "";
            Integer value = NUMBERS.get(word);
            if (value != null) {
                part += value;
                number = true;
            } else if (number && word.equals("hundred")) {
                part *= 100;
            } else if (number && (word.equals("thousand") || word.equals("million"))) {
                whole += part * (word.equals("thousand") ? 1_000 : 1_000_000);
                part = 0;
            } else if (!(number && word.equals("and") && i + 1 < words.length && NUMBERS.containsKey(words[i + 1]))) {
                if (number) out.add(String.valueOf(whole + part));
                whole = 0;
                part = 0;
                number = false;
                if (!word.isEmpty()) out.add(word);
            }
        }
        return String.join(" ", out);
    }

    /** These begin a question... */
    private static final Set<String> QUESTION = Set.of("who", "what", "why", "when", "where", "how", "which", "who's", "what's", "why's",
            "when's", "where's", "how's");
    /** ...and these do if one of the others comes next: "do you", but not "do it". */
    private static final Set<String> HELPER = Set.of("do", "does", "did", "is", "are", "am", "can", "could", "will", "would", "should",
            "have", "has", "was", "were", "don't", "didn't", "aren't", "isn't", "can't", "won't");
    private static final Set<String> WHOM = Set.of("i", "you", "he", "she", "we", "they", "it", "there", "my", "your", "this", "that",
            "anyone", "anybody", "someone", "somebody");

    /** What was said the way somebody would write it: "who are you" becomes "Who are you?". */
    static String neat(String said) {
        String[] words = said.split(" ");
        boolean asks = QUESTION.contains(words[0]) && !said.startsWith("what a ")
                || words.length > 2 && HELPER.contains(words[0]) && WHOM.contains(words[1]) && !said.matches("do (it|that|this) .*");
        return Talk.capital(said.replaceAll("\\bi\\b", "I")) + (asks ? "?" : "");
    }
}
