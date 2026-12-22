package com.mythicpowers.chat;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * The two files the powers need to understand speech (2.5.0): the program (Vosk) and the English language for it. Both are free
 * and too big for the plugin's jar, so the server downloads them once, into plugins/MythicPowers/speech.
 * <p>
 * Only these exact two files are ever used: whatever has another checksum is thrown away. A server without internet can get them
 * by hand, they only have to be put into that folder.
 */
final class SpeechFiles implements Hearing.Library {

    private record Source(String name, String from, long size, String sha256) {}

    private static final Source PROGRAM = new Source("vosk-0.3.45.jar",
            "https://repo1.maven.org/maven2/com/alphacephei/vosk/0.3.45/vosk-0.3.45.jar",
            25_861_916L, "9e38e96e4448a41d889bb254b2f8424945554945c6e77e1cd97a3d8633fac2ba");
    private static final String MODEL = "vosk-model-small-en-us-0.15";
    private static final Source LANGUAGE = new Source(MODEL + ".zip",
            "https://alphacephei.com/vosk/models/" + MODEL + ".zip",
            41_205_931L, "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498");
    /** This file is written into the model's folder last: without it the folder is only half unpacked. */
    private static final String READY = "ready";
    /** The unpacked model has about 68 MB. A file that unpacks to more than this isn't it. */
    private static final long MOST = 300_000_000L;

    private final Path folder;

    /** @param folder plugins/MythicPowers/speech */
    SpeechFiles(Path folder) {
        this.folder = folder;
    }

    private Path program() {
        return folder.resolve(PROGRAM.name());
    }

    private Path language() {
        return folder.resolve(MODEL);
    }

    @Override
    public Hearing.Ears open() throws Exception {
        return new Vosk(program(), language(), SpeechFiles.class.getClassLoader());
    }

    /** Why this computer can't run Vosk at all, or null: there is only a library for normal PCs and servers, and for Macs. */
    @Override
    public String unsupported() {
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String chip = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (system.contains("mac") || system.contains("darwin")) return null;
        boolean known = system.contains("linux") || system.contains("windows");
        if (known && (chip.equals("amd64") || chip.equals("x86_64"))) return null;
        return "the speech program (Vosk) doesn't exist for this server's computer (" + System.getProperty("os.name") + ", "
                + System.getProperty("os.arch") + "). It needs a 64-bit Intel or AMD processor";
    }

    /** True if nothing has to be downloaded anymore. */
    @Override
    public boolean ready() {
        try {
            return Files.isRegularFile(program()) && Files.size(program()) == PROGRAM.size() && unpacked();
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * Downloads what is missing. This can take minutes, so never on the main thread.
     *
     * @param percent is told how far it is
     */
    @Override
    public void prepare(IntConsumer percent) throws IOException, InterruptedException {
        Files.createDirectories(folder);
        long all = PROGRAM.size() + LANGUAGE.size();
        fetch(PROGRAM, done -> percent.accept((int) (done * 100 / all)));
        if (!unpacked()) {
            Path zip = fetch(LANGUAGE, done -> percent.accept((int) ((PROGRAM.size() + done) * 100 / all)));
            unpack(zip);
            Files.deleteIfExists(zip);
        }
        percent.accept(100);
    }

    /** How to get the files by hand, for the console. */
    @Override
    public String byHand() {
        return "You can also download " + PROGRAM.from() + " and " + LANGUAGE.from() + " yourself and put both files into " + folder;
    }

    private boolean unpacked() throws IOException {
        Path ready = language().resolve(READY);
        return Files.isRegularFile(ready) && Files.readString(ready).trim().equals(LANGUAGE.sha256());
    }

    private interface Progress {
        void at(long bytes);
    }

    /** The file, from the folder if it is there already, else from the internet. */
    private Path fetch(Source source, Progress progress) throws IOException, InterruptedException {
        Path file = folder.resolve(source.name());
        if (Files.isRegularFile(file) && Files.size(file) == source.size() && checksum(file).equals(source.sha256())) {
            progress.at(source.size());
            return file;
        }
        Path part = folder.resolve(source.name() + ".part");
        try {
            MessageDigest digest = sha256();
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20))
                    .followRedirects(HttpClient.Redirect.NORMAL).build();
            // (newer versions of Java count the whole download for this, not only the wait for its beginning)
            HttpRequest request = HttpRequest.newBuilder(URI.create(source.from())).timeout(Duration.ofMinutes(20)).GET().build();
            HttpResponse<InputStream> answer = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = answer.body(); OutputStream out = Files.newOutputStream(part)) {
                if (answer.statusCode() != 200) {
                    throw new IOException(URI.create(source.from()).getHost() + " answered with error " + answer.statusCode());
                }
                byte[] some = new byte[1 << 16];
                long done = 0;
                for (int n = in.read(some); n >= 0; n = in.read(some)) {
                    if (Thread.interrupted()) throw new InterruptedException();
                    done += n;
                    if (done > source.size()) break;
                    out.write(some, 0, n);
                    digest.update(some, 0, n);
                    progress.at(done);
                }
            }
            if (Files.size(part) != source.size() || !HexFormat.of().formatHex(digest.digest()).equals(source.sha256())) {
                throw new IOException(source.name() + " didn't arrive the way it should be, so it isn't used");
            }
            move(part, file);
            return file;
        } finally {
            Files.deleteIfExists(part);
        }
    }

    private void unpack(Path zip) throws IOException {
        Path to = language();
        Files.deleteIfExists(to.resolve(READY));
        Path home = folder.toAbsolutePath().normalize();
        long all = 0;
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(zip))) {
            byte[] some = new byte[1 << 16];
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                // (everything in it is in one folder with the model's name, and nothing may be written anywhere else)
                Path file = home.resolve(entry.getName()).normalize();
                if (!file.startsWith(to.toAbsolutePath().normalize())) throw new IOException(zip.getFileName() + " has a file that doesn't belong there");
                if (entry.isDirectory()) {
                    Files.createDirectories(file);
                    continue;
                }
                Files.createDirectories(file.getParent());
                try (OutputStream out = Files.newOutputStream(file)) {
                    for (int n = in.read(some); n >= 0; n = in.read(some)) {
                        all += n;
                        if (all > MOST) throw new IOException(zip.getFileName() + " is much too big");
                        out.write(some, 0, n);
                    }
                }
            }
        }
        Files.writeString(to.resolve(READY), LANGUAGE.sha256());
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String checksum(Path file) throws IOException {
        MessageDigest digest = sha256();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] some = new byte[1 << 16];
            for (int n = in.read(some); n >= 0; n = in.read(some)) digest.update(some, 0, n);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            // every Java has it
            throw new IllegalStateException(ex);
        }
    }
}
