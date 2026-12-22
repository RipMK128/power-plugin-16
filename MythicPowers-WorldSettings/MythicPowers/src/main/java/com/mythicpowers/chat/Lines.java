package com.mythicpowers.chat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the powers say, and the words they understand (2.3.0, /chat): read from the text files in the jar, which are in
 * src/main/resources/chat. common.js explains how they are written, and words.js how the words are.
 * <p>
 * Every file is one big piece of text inside CHAT(`...`);. That makes it a little script, so chat/try-chat.html can read
 * the very same files in a browser: there you can talk to every power without a server.
 */
final class Lines {

    /** "joke: one | another": a topic begins at the start of a line, everything indented below it belongs to it too. */
    private static final Pattern TOPIC = Pattern.compile("^(!?[a-z0-9-]+):(.*)$");

    /** Section ("words", "all", "common", "ember"...), then topic, then everything written there, in the order of the file. */
    private final Map<String, Map<String, List<String>>> sections = new HashMap<>();

    /**
     * Adds one of the files.
     *
     * @return false if it isn't one (nothing between two backticks)
     */
    boolean read(String file) {
        int from = file.indexOf('`');
        int to = file.lastIndexOf('`');
        if (from < 0 || to <= from) return false;
        Map<String, List<String>> section = null;
        List<String> topic = null;
        for (String line : file.substring(from + 1, to).split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) continue;
            if (line.startsWith("==")) {
                section = sections.computeIfAbsent(line.substring(2).trim().toLowerCase(Locale.ROOT), k -> new LinkedHashMap<>());
                topic = null;
                continue;
            }
            String text = line;
            if (!Character.isWhitespace(line.charAt(0))) {
                Matcher m = TOPIC.matcher(line);
                if (section == null || !m.matches()) {
                    topic = null;
                    continue;
                }
                topic = section.computeIfAbsent(m.group(1), k -> new ArrayList<>());
                text = m.group(2);
            }
            if (topic == null) continue;
            for (String entry : text.trim().split(" \\| ")) {
                if (!entry.isBlank()) topic.add(entry.trim());
            }
        }
        return true;
    }

    /** Everything written about a topic in one section (nothing: an empty list). */
    List<String> get(String section, String topic) {
        return section(section).getOrDefault(topic, List.of());
    }

    boolean has(String section, String topic) {
        return !get(section, topic).isEmpty();
    }

    /** All topics of a section, in the order of the file. */
    Map<String, List<String>> section(String name) {
        return sections.getOrDefault(name, Map.of());
    }
}
