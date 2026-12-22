package com.mythicpowers.chat;

import io.papermc.paper.registry.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Function;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;

/** Stand-ins for what a real server has: its lists of sounds and effects, and (Fake) any of its interfaces. */
public final class FakeRegistries implements RegistryAccess {
    private static NamespacedKey key(Object o) { Key k = o instanceof Key x ? x : o instanceof TypedKey<?> t ? t.key() : Key.key(String.valueOf(o)); return new NamespacedKey(k.namespace(), k.value()); }
    @SuppressWarnings({"unchecked", "rawtypes"}) private static <T extends Keyed> Registry<T> make(Class<?> type) {
        Map<String, Object> made = new HashMap<>();
        Fake.Does one = a -> type == org.bukkit.potion.PotionEffectType.class ? made.computeIfAbsent(String.valueOf(key(a[0])), k -> new FakeEffect(key(a[0]))) : type == null || !type.isInterface() ? null : made.computeIfAbsent(String.valueOf(key(a[0])), k -> { NamespacedKey n = key(a[0]); return Fake.of(type, Map.of("getKey", x -> n, "key", x -> n, "name", x -> n.getKey())); });
        return Fake.of(Registry.class, Map.of("get", one, "getOrThrow", one, "iterator", a -> Collections.emptyIterator()));
    }
    @SuppressWarnings({"unchecked", "removal"}) public <T extends Keyed> Registry<T> getRegistry(Class<T> c) { return make(c); }
    @SuppressWarnings("unchecked") public <T extends Keyed> Registry<T> getRegistry(RegistryKey<T> k) { String n = k.key().value(); return make(n.equals("sound_event") ? Sound.class : n.equals("attribute") ? Attribute.class : n.equals("mob_effect") ? org.bukkit.potion.PotionEffectType.class : null); }
}

/** Stand-ins for the server's interfaces: what isn't given returns nothing. */
final class Fake {
    interface Does { Object it(Object[] a) throws Throwable; }
    @SuppressWarnings("unchecked") static <T> T of(Class<T> type, Map<String, Does> does) {
        Object[] self = new Object[1];
        self[0] = Proxy.newProxyInstance(Fake.class.getClassLoader(), new Class<?>[]{type}, (me, m, a) -> {
            Does d = does.get(m.getName()); if (d != null) return d.it(a == null ? new Object[0] : a);
            switch (m.getName()) { case "equals": return me == a[0]; case "hashCode": return System.identityHashCode(me); case "toString": return "fake " + type.getSimpleName(); default: }
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false; if (r == int.class) return 0; if (r == long.class) return 0L; if (r == double.class) return 0.0; if (r == float.class) return 0F; if (r == byte.class) return (byte)0; if (r == short.class) return (short)0; if (r == char.class) return (char)0;
            if (r == String.class) return ""; if (r == Component.class) return Component.empty(); if (r == List.class || r == Collection.class) return List.of(); if (r == Set.class) return Set.of(); return null;
        });
        return (T)self[0];
    }
    static void put(Object on, String field, Object value) throws Exception { Class<?> c = on instanceof Class<?> k ? k : on.getClass(); for (; c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(field); f.setAccessible(true); f.set(on instanceof Class<?> ? null : on, value); return; } catch (NoSuchFieldException ex) { } throw new NoSuchFieldException(field); }
    static Object get(Object on, String field) throws Exception { Class<?> c = on.getClass(); for (; c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(field); f.setAccessible(true); return f.get(on); } catch (NoSuchFieldException ex) { } throw new NoSuchFieldException(field); }
}

final class FakeEffect extends org.bukkit.potion.PotionEffectType {
    private final org.bukkit.NamespacedKey key;
    FakeEffect(org.bukkit.NamespacedKey key) { this.key = key; }
    public org.bukkit.potion.PotionEffect createEffect(int a0, int a1) { return null; }
    public boolean isInstant() { return false; }
    public org.bukkit.potion.PotionEffectTypeCategory getCategory() { return null; }
    public org.bukkit.Color getColor() { return null; }
    public double getDurationModifier() { return 0; }
    public int getId() { return 0; }
    public java.lang.String getName() { return key.getKey().toUpperCase(); }
    public java.util.Map<org.bukkit.attribute.Attribute, org.bukkit.attribute.AttributeModifier> getEffectAttributes() { return null; }
    public double getAttributeModifierAmount(org.bukkit.attribute.Attribute a0, int a1) { return 0; }
    public org.bukkit.potion.PotionEffectType.Category getEffectCategory() { return null; }
    public org.bukkit.NamespacedKey getKey() { return key; }
    public String translationKey() { return "effect." + key.getKey(); }
    public String getTranslationKey() { return translationKey(); }
}
