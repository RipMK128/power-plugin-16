package com.mythicpowers.chat;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * 2.5.0: the link to Simple Voice Chat, the plugin that brings the voices of the players who have its mod to this server.
 * MythicPowers works without it, so none of its classes are named in the code: everything goes through its public API by
 * reflection, like with ViaVersion, Geyser and Vosk.
 *
 * <p>Simple Voice Chat asks its add-ons for their events once, right after the server has started. From then on every 20
 * milliseconds of a player's voice arrive here as one packet, on Simple Voice Chat's own thread. The packets are only read:
 * the other players hear each other exactly like before.
 */
final class VoiceHook implements Hearing.Link {
    /** Its name as a plugin. plugin.yml has it under softdepend, so it is there before MythicPowers starts. */
    static final String PLUGIN = "voicechat";
    private static final String API = "de.maxhenkel.voicechat.api.";
    /** Other add-ons use 0 and higher ones go first: whoever mutes a player cancels the packet before it gets here. */
    private static final int AFTER_OTHERS = -100;
    private final Hearing hearing;
    private final Logger log;
    private final Class<?> addon;
    private final Class<?> server;
    private final Class<?> spoke;
    private final Method register;
    private final Method connectionOf;
    private final Method distance;
    private final Method decoder;
    private final Method decode;
    private final Method reset;
    private final Method close;
    private final Method sender;
    private final Method packet;
    private final Method sound;
    private final Method player;
    private final Method uuid;
    private final Method inGroup;
    private final Method installed;
    private final Method connected;
    private final Method disabled;
    /** Older versions can't tell whether a microphone is muted: null then. */
    private final Method muted;
    private volatile Object api;
    private volatile boolean complained;

    VoiceHook(ClassLoader loader, Hearing hearing, Logger log) throws ReflectiveOperationException {
        this.hearing = hearing;
        this.log = log;
        this.addon = type(loader, "VoicechatPlugin");
        this.server = type(loader, "VoicechatServerApi");
        this.spoke = type(loader, "events.MicrophonePacketEvent");
        this.register = type(loader, "events.EventRegistration").getMethod("registerEvent", Class.class, Consumer.class, int.class);
        this.connectionOf = this.server.getMethod("getConnectionOf", UUID.class);
        this.distance = this.server.getMethod("getVoiceChatDistance");
        this.decoder = this.server.getMethod("createDecoder");
        Class<?> opus = type(loader, "opus.OpusDecoder");
        this.decode = opus.getMethod("decode", byte[].class);
        this.reset = opus.getMethod("resetState");
        this.close = opus.getMethod("close");
        this.sender = this.spoke.getMethod("getSenderConnection");
        this.packet = type(loader, "events.PacketEvent").getMethod("getPacket");
        this.sound = type(loader, "packets.MicrophonePacket").getMethod("getOpusEncodedData");
        Class<?> connection = type(loader, "VoicechatConnection");
        this.player = connection.getMethod("getPlayer");
        this.uuid = type(loader, "Entity").getMethod("getUuid");
        this.inGroup = connection.getMethod("isInGroup");
        this.installed = connection.getMethod("isInstalled");
        this.connected = connection.getMethod("isConnected");
        this.disabled = connection.getMethod("isDisabled");
        Method silent = null;

        try {
            silent = connection.getMethod("isMuted");
        } catch (NoSuchMethodException ex) {
            // an older version
        }

        this.muted = silent;
    }

    private static Class<?> type(ClassLoader loader, String name) throws ClassNotFoundException {
        return Class.forName(API + name, true, loader);
    }

    /** Tells Simple Voice Chat about MythicPowers. A server without it stays the way it was: powers only read. */
    static void connect(Hearing hearing, Logger log) {
        Plugin mod = Bukkit.getPluginManager().getPlugin(PLUGIN);
        if (mod == null || !mod.isEnabled()) {
            return;
        }

        try {
            ClassLoader loader = mod.getClass().getClassLoader();
            Class<?> service = type(loader, "BukkitVoicechatService");
            Object it = Bukkit.getServicesManager().load(service);
            if (it == null) {
                throw new IllegalStateException("it isn't running");
            }

            VoiceHook link = new VoiceHook(loader, hearing, log);
            service.getMethod("registerPlugin", link.addon).invoke(it, link.addon());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            log.warning(
                "The powers can't hear (writing to them works): this version of Simple Voice Chat ("
                    + mod.getPluginMeta().getVersion()
                    + ") doesn't work with MythicPowers: "
                    + Hearing.message(real(ex))
                    + "."
            );
        }
    }

    /** What Simple Voice Chat gets to see of MythicPowers: its interface VoicechatPlugin. */
    Object addon() {
        InvocationHandler answers = (self, method, args) -> {
            switch (method.getName()) {
                case "getPluginId" -> {
                    return "mythicpowers";
                }
                case "initialize" -> {
                    this.start(args[0]);
                    return null;
                }
                case "registerEvents" -> {
                    Consumer<Object> heard = this::heard;
                    this.register.invoke(args[0], this.spoke, heard, AFTER_OTHERS);
                    return null;
                }
                case "equals" -> {
                    return self == args[0];
                }
                case "hashCode" -> {
                    return System.identityHashCode(self);
                }
                case "toString" -> {
                    return "MythicPowers";
                }
                default -> {
                    return method.isDefault() ? InvocationHandler.invokeDefault(self, method, args) : null;
                }
            }
        };
        return Proxy.newProxyInstance(this.addon.getClassLoader(), new Class<?>[]{this.addon}, answers);
    }

    private void start(Object voicechat) {
        if (this.server.isInstance(voicechat)) {
            this.api = voicechat;
            this.hearing.link(this);
        }
    }

    /** 20 milliseconds of somebody's voice, or an empty packet when they stop talking. */
    private void heard(Object event) {
        try {
            Object connection = this.sender.invoke(event);
            if (connection != null) {
                UUID who = (UUID)this.uuid.invoke(this.player.invoke(connection));
                byte[] voice = (byte[])this.sound.invoke(this.packet.invoke(event));
                this.hearing.hear(who, voice, (Boolean)this.inGroup.invoke(connection));
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            // once is enough: this happens 50 times a second
            if (!this.complained) {
                this.complained = true;
                this.log.log(Level.WARNING, "The powers can't hear somebody (writing to them works).", real(ex));
            }
        }
    }

    @Override
    public Hearing.Mic mic(UUID player) {
        try {
            Object connection = this.connectionOf.invoke(this.api, player);
            if (connection == null || !this.is(this.installed, connection)) {
                return Hearing.Mic.NONE;
            }

            return this.is(this.connected, connection)
                    && !this.is(this.disabled, connection)
                    && (this.muted == null || !this.is(this.muted, connection))
                ? Hearing.Mic.ON
                : Hearing.Mic.OFF;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return Hearing.Mic.NONE;
        }
    }

    private boolean is(Method what, Object connection) throws ReflectiveOperationException {
        return Boolean.TRUE.equals(what.invoke(connection));
    }

    @Override
    public double distance() {
        try {
            return ((Number)this.distance.invoke(this.api)).doubleValue();
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return 48.0;
        }
    }

    @Override
    public Hearing.Unpacker unpacker() {
        Object opus = this.call(this.decoder, this.api);
        if (opus == null) {
            throw new IllegalStateException("Simple Voice Chat can't unpack voices on this computer");
        }

        return new Hearing.Unpacker() {
            @Override
            public short[] unpack(byte[] packet) {
                return (short[])VoiceHook.this.call(VoiceHook.this.decode, opus, (Object)packet);
            }

            @Override
            public void reset() {
                VoiceHook.this.call(VoiceHook.this.reset, opus);
            }

            @Override
            public void close() {
                VoiceHook.this.call(VoiceHook.this.close, opus);
            }
        };
    }

    private Object call(Method what, Object on, Object... with) {
        try {
            return what.invoke(on, with);
        } catch (ReflectiveOperationException ex) {
            Throwable real = real(ex);
            throw real instanceof RuntimeException runtime ? runtime : new IllegalStateException(Hearing.message(real), real);
        }
    }

    private static Throwable real(Throwable ex) {
        return ex instanceof InvocationTargetException && ex.getCause() != null ? ex.getCause() : ex;
    }
}
