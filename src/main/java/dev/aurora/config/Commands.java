package dev.aurora.config;

import dev.aurora.AuroraClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Чат-команды клиента: .cfg dir | list | save <имя> | load <имя>. */
public final class Commands {
    private Commands() {}

    private static void say(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("[" + AuroraClient.NAME + "] " + s), false);
    }

    private static String clean(String n) {
        return n.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    public static void handle(String msg) {
        String[] a = msg.trim().split("\\s+");
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        switch (sub) {
            case "dir" -> say(ConfigManager.openFolder() ? "Папка с конфигами открыта" : "Не удалось открыть папку");
            case "list" -> say("Конфиги: " + (ConfigManager.list().isEmpty() ? "нет" : String.join(", ", ConfigManager.list())));
            case "save" -> {
                String n = a.length > 2 ? clean(a[2]) : "";
                if (n.isEmpty()) say(".cfg save <имя>");
                else say(ConfigManager.save(n) ? "Сохранено: " + n : "Ошибка сохранения");
            }
            case "load" -> {
                String n = a.length > 2 ? clean(a[2]) : "";
                if (n.isEmpty()) say(".cfg load <имя>");
                else say(ConfigManager.load(n) ? "Загружено: " + n : "Конфиг не найден");
            }
            default -> say(".cfg dir | list | save <имя> | load <имя>");
        }
    }
}
