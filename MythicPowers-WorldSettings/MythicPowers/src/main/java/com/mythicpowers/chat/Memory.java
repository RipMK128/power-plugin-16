package com.mythicpowers.chat;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * How much memory is free on this computer (2.5.0). Understanding speech needs about 300 MB outside of what Java itself was given
 * (-Xmx). On a small rented server that could be more than there is, and then the host would stop the whole server. So Hearing
 * asks here first.
 */
final class Memory {

    private static final long MB = 1024 * 1024;

    private Memory() {
    }

    /** The free memory in MB, or -1 if nobody knows. */
    static long free() {
        long free = -1;
        // Linux: what the whole computer has left, and what this container (a rented server mostly is one) may still use
        free = least(free, meminfo(Path.of("/proc/meminfo")));
        free = least(free, container(Path.of("/sys/fs/cgroup"), "memory.max", "memory.current", "inactive_file"));
        free = least(free, container(Path.of("/sys/fs/cgroup/memory"), "memory.limit_in_bytes", "memory.usage_in_bytes", "total_inactive_file"));
        // (macOS keeps old files in all the memory that nothing needs, and Java calls none of that free. A Mac would always look
        // full, so there it is better not to know)
        boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
        if (free < 0 && !mac && ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean computer) {
            free = computer.getFreeMemorySize();
        }
        return free < 0 ? -1 : free / MB;
    }

    /** So much more memory (in MB) Java itself may still take, because -Xmx allows it. */
    static long promised() {
        Runtime java = Runtime.getRuntime();
        return Math.max(0, java.maxMemory() - java.totalMemory()) / MB;
    }

    private static long least(long a, long b) {
        return a < 0 ? b : b < 0 ? a : Math.min(a, b);
    }

    /** "MemAvailable:   12345 kB", in bytes. */
    static long meminfo(Path file) {
        return line(file, "MemAvailable:") * 1024;
    }

    /** What a container may still use: its limit without what is in use. Files the system only keeps in case don't count. */
    static long container(Path folder, String limit, String used, String cache) {
        long most = number(folder.resolve(limit));
        long now = number(folder.resolve(used));
        // (no limit is "max", or a number bigger than any memory)
        if (most < 0 || now < 0 || most > 1L << 50) return -1;
        return Math.max(0, most - now + Math.max(0, line(folder.resolve("memory.stat"), cache)));
    }

    /** The number in a file that has nothing else in it, or -1. */
    private static long number(Path file) {
        try {
            return Files.isReadable(file) ? Long.parseLong(Files.readString(file).trim()) : -1;
        } catch (IOException | NumberFormatException ex) {
            return -1;
        }
    }

    /** The number after a word at the start of a line, or -1. */
    private static long line(Path file, String word) {
        try {
            if (!Files.isReadable(file)) return -1;
            for (String line : Files.readAllLines(file)) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length > 1 && parts[0].equals(word)) return Long.parseLong(parts[1]);
            }
        } catch (IOException | NumberFormatException ex) {
            // then nobody knows
        }
        return -1;
    }
}
