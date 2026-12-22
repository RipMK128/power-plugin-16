package com.mythicpowers.chat;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vosk, the free program that turns speech into text (2.5.0, alphacephei.com/vosk). It runs on the server itself, so nothing a
 * player says is sent anywhere.
 * <p>
 * It isn't part of the MythicPowers jar (it is 25 MB, and most servers may never need it): SpeechFiles downloads it, and this
 * class loads it from there. That is why everything here goes through reflection. It needs JNA to call its native library,
 * which every Paper server has.
 */
final class Vosk implements Hearing.Ears {

    /** What Vosk answers: {"text" : "void who are you"}, or "partial" while somebody is still speaking. */
    private static final Pattern TEXT = Pattern.compile("\"(?:text|partial)\"\\s*:\\s*\"([^\"]*)\"");

    private final URLClassLoader loader;
    private final AutoCloseable model;
    private final Constructor<?> recognizer;
    private final Method accept;
    private final Method result;
    private final Method partial;
    private final Method rest;
    /** Everything that has to be closed again before the model is. */
    private final List<AutoCloseable> open = new ArrayList<>();

    /**
     * Loads it. That takes a second or two and about 300 MB of memory (outside of Java's own), so never on the main thread.
     *
     * @param jar   the Vosk jar
     * @param model the folder with the language. Better a short way from where the server runs than a full one: the library
     *              can't read every letter that can be in a Windows user name
     */
    Vosk(Path jar, Path model, ClassLoader parent) throws Exception {
        loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, parent);
        Thread thread = Thread.currentThread();
        ClassLoader before = thread.getContextClassLoader();
        // (on Windows Vosk looks for its library with this class loader)
        thread.setContextClassLoader(loader);
        try {
            Class<?> library = Class.forName("org.vosk.LibVosk", true, loader);
            library.getMethod("vosk_set_log_level", int.class).invoke(null, -1);
            Class<?> models = Class.forName("org.vosk.Model", true, loader);
            this.model = (AutoCloseable) models.getConstructor(String.class).newInstance(model.toString());
            Class<?> recognizers = Class.forName("org.vosk.Recognizer", true, loader);
            recognizer = recognizers.getConstructor(models, float.class);
            accept = recognizers.getMethod("acceptWaveForm", short[].class, int.class);
            result = recognizers.getMethod("getResult");
            partial = recognizers.getMethod("getPartialResult");
            rest = recognizers.getMethod("getFinalResult");
        } catch (Throwable ex) {
            loader.close();
            throw plain(ex);
        } finally {
            thread.setContextClassLoader(before);
        }
    }

    @Override
    public Hearing.Ear ear() throws Exception {
        try {
            Object one = recognizer.newInstance(model, (float) Hearing.RATE);
            synchronized (open) {
                open.add((AutoCloseable) one);
            }
            return new VoskEar(one);
        } catch (Throwable ex) {
            throw plain(ex);
        }
    }

    /** Gives all of its memory back. Nobody may be using one of its ears anymore: that would crash the whole server. */
    @Override
    public void close() throws Exception {
        synchronized (open) {
            for (AutoCloseable one : open) one.close();
            open.clear();
        }
        model.close();
        loader.close();
    }

    /** The real reason of an error, as something that can be caught as an exception: a missing library is an Error in Java. */
    private static Exception plain(Throwable ex) {
        Throwable real = ex;
        while ((real instanceof InvocationTargetException || real instanceof ExceptionInInitializerError) && real.getCause() != null) {
            real = real.getCause();
        }
        if (real instanceof Exception e) return e;
        return new IOException(real.getClass().getSimpleName() + (real.getMessage() == null ? "" : ": " + real.getMessage()), real);
    }

    private final class VoskEar implements Hearing.Ear {
        private final Object it;

        VoskEar(Object it) {
            this.it = it;
        }

        @Override
        public boolean accept(short[] sound, int length) throws Exception {
            return (boolean) call(accept, sound, length);
        }

        @Override
        public String sentence() throws Exception {
            return text(call(result));
        }

        @Override
        public String partial() throws Exception {
            return text(call(partial));
        }

        @Override
        public String rest() throws Exception {
            return text(call(rest));
        }

        private Object call(Method what, Object... with) throws Exception {
            try {
                return what.invoke(it, with);
            } catch (Throwable ex) {
                throw plain(ex);
            }
        }

        private String text(Object json) {
            Matcher m = TEXT.matcher(String.valueOf(json));
            return m.find() ? m.group(1).trim() : "";
        }
    }
}
