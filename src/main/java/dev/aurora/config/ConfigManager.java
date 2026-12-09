package dev.aurora.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.aurora.gui.Notifications;
import dev.aurora.hud.HudLayout;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

/** Конфиги в .minecraft/config/catvisuals/<имя>.json: модули, клавиши, настройки и позиции HUD. */
public final class ConfigManager {
    private static boolean loading;

    private ConfigManager() {}

    private static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("catvisuals");
    }

    /** Имена сохранённых конфигов. */
    public static java.util.List<String> list() {
        java.util.List<String> out = new java.util.ArrayList<>();
        try {
            Files.createDirectories(dir());
            try (var st = Files.list(dir())) {
                st.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".json"))
                        .forEach(n -> out.add(n.substring(0, n.length() - 5)));
            }
        } catch (Exception ignored) {}
        java.util.Collections.sort(out);
        return out;
    }

    /** Открывает папку с конфигами в проводнике системы. */
    public static boolean openFolder() {
        try {
            Files.createDirectories(dir());
            String path = dir().toAbsolutePath().toString();
            String os = System.getProperty("os.name", "").toLowerCase();
            String[] cmd = os.contains("win") ? new String[]{"explorer.exe", path}
                    : os.contains("mac") ? new String[]{"open", path} : new String[]{"xdg-open", path};
            new ProcessBuilder(cmd).start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean save(String name) {
        if (loading) return false;
        try {
            Files.createDirectories(dir());
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.isEnabled());
                o.addProperty("bind", m.bind);
                JsonObject st = new JsonObject();
                for (Setting s : m.settings) {
                    if (s instanceof Setting.Bool b) st.addProperty(s.name, b.get());
                    else if (s instanceof Setting.Num n) st.addProperty(s.name, n.get());
                    else if (s instanceof Setting.Mode md) st.addProperty(s.name, md.index());
                    else if (s instanceof Setting.ColorPick cp) st.addProperty(s.name, cp.get());
                }
                o.add("settings", st);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            JsonObject hud = new JsonObject();
            for (Map.Entry<String, double[]> e : HudLayout.offsets().entrySet()) {
                JsonArray a = new JsonArray();
                a.add(e.getValue()[0]);
                a.add(e.getValue()[1]);
                hud.add(e.getKey(), a);
            }
            root.add("hud", hud);
            Files.writeString(dir().resolve(name + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(root));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean load(String name) {
        Path file = dir().resolve(name + ".json");
        if (!Files.exists(file)) return false;
        loading = true;
        Notifications.muted = true;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : ModuleManager.all()) {
                if (!mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                if (o.has("bind")) m.bind = o.get("bind").getAsInt();
                if (o.has("settings")) {
                    JsonObject st = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) {
                        if (!st.has(s.name)) continue;
                        JsonElement v = st.get(s.name);
                        if (s instanceof Setting.Bool b) b.set(v.getAsBoolean());
                        else if (s instanceof Setting.Num n) n.set(v.getAsDouble());
                        else if (s instanceof Setting.Mode md) md.setIndex(v.getAsInt());
                        else if (s instanceof Setting.ColorPick cp) cp.setColor(v.getAsInt());
                    }
                }
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
            }
            if (root.has("hud")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("hud").entrySet()) {
                    JsonArray a = e.getValue().getAsJsonArray();
                    double[] off = HudLayout.offset(e.getKey());
                    off[0] = a.get(0).getAsDouble();
                    off[1] = a.get(1).getAsDouble();
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            Notifications.muted = false;
            loading = false;
        }
    }
}
