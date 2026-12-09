package dev.aurora.gui;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

/** Офлайн-аккаунты (ники) для AltManager. Смена ника делается через рефлексию, чтобы не зависеть от версии. */
public final class AccountManager {
    public static final List<String> ACCOUNTS = new ArrayList<>();
    public static String last = "";

    private AccountManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("catvisuals").resolve("accounts.txt");
    }

    public static void load() {
        ACCOUNTS.clear();
        try {
            if (Files.exists(file())) {
                for (String l : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                    l = l.trim();
                    if (!l.isEmpty() && !ACCOUNTS.contains(l)) ACCOUNTS.add(l);
                }
            }
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.write(file(), ACCOUNTS, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static boolean add(String raw) {
        final String name = raw.trim();
        if (name.isEmpty() || ACCOUNTS.stream().anyMatch(a -> a.equalsIgnoreCase(name))) return false;
        ACCOUNTS.add(name);
        save();
        return true;
    }

    public static void remove(int i) {
        if (i >= 0 && i < ACCOUNTS.size()) {
            ACCOUNTS.remove(i);
            save();
        }
    }

    public static void clear() {
        ACCOUNTS.clear();
        save();
    }

    /** Меняет текущий ник (офлайн-сессия). Возвращает true при успехе. */
    public static boolean login(String name) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            Object old = mc.getSession();
            Class<?> sc = old.getClass();
            UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            Object session = null;
            for (Constructor<?> c : sc.getDeclaredConstructors()) {
                Class<?>[] pt = c.getParameterTypes();
                Object[] args = new Object[pt.length];
                int strings = 0;
                boolean ok = true;
                for (int i = 0; i < pt.length; i++) {
                    if (pt[i] == String.class) args[i] = strings++ == 0 ? name : "0";
                    else if (pt[i] == UUID.class) args[i] = uuid;
                    else if (pt[i] == Optional.class) args[i] = Optional.empty();
                    else if (pt[i].isEnum() && pt[i].getEnumConstants().length > 0) {
                        Object pick = pt[i].getEnumConstants()[0];
                        for (Object e : pt[i].getEnumConstants()) if (e.toString().equalsIgnoreCase("legacy")) pick = e;
                        args[i] = pick;
                    } else ok = false;
                }
                if (!ok) continue;
                c.setAccessible(true);
                session = c.newInstance(args);
                break;
            }
            if (session == null) return false;
            for (Field f : MinecraftClient.class.getDeclaredFields()) {
                if (f.getType() == sc && !Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    f.set(mc, session);
                    last = name;
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
