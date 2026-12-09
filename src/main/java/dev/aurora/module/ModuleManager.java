package dev.aurora.module;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import dev.aurora.module.impl.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static void init() {
        // порядок регистрации = порядок в ClickGUI
        // HUD
        MODULES.add(new Watermark());
        MODULES.add(new ArrayListHud());
        MODULES.add(new Keystrokes());
        MODULES.add(new ArmorHud());
        MODULES.add(new PotionsHud());
        MODULES.add(new TargetHud());
        MODULES.add(new ArmorWarning());
        MODULES.add(new Keybinds());
        MODULES.add(new MusicInfo());
        // VISUALS
        MODULES.add(new Viewmodel());
        MODULES.add(new CustomModel());
        MODULES.add(new ChinaHat());
        MODULES.add(new Cosmetics());
        MODULES.add(new Trails());
        MODULES.add(new Fullbright());
        MODULES.add(new AspectRatio());
        // WORLD
        MODULES.add(new TargetEsp());
        MODULES.add(new JumpCircle());
        MODULES.add(new BlockOutline());
        MODULES.add(new BreakHighlight());
        MODULES.add(new CustomParticles());
        MODULES.add(new Snow());
        MODULES.add(new HitColor());
        MODULES.add(new Predictions());
        // INFO
        MODULES.add(new Coordinates());
        MODULES.add(new Info());
        MODULES.add(new FtHelper());
        MODULES.add(new RadiusHelper());
        // CLIENT
        MODULES.add(new Sprint());
        MODULES.add(new Optimizer());
        MODULES.add(new Animations());
        MODULES.add(new Configs());
        MODULES.add(new Interface());
    }

    public static List<Module> all() {
        return MODULES;
    }

    public static List<Module> byCategory(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == category) out.add(m);
        return out;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> type) {
        for (Module m : MODULES) if (type.isInstance(m)) return (T) m;
        return null;
    }

    public static void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        Targeting.tick();
        long handle = mc.getWindow().getHandle();
        for (Module m : MODULES) {
            if (m.isEnabled()) m.onTick();
            // бинды работают только вне экранов (чат, GUI и т.д.)
            if (m.bind != GLFW.GLFW_KEY_UNKNOWN && mc.currentScreen == null) {
                boolean down = GLFW.glfwGetKey(handle, m.bind) == GLFW.GLFW_PRESS;
                if (down && !m.keyDown) m.toggle();
                m.keyDown = down;
            }
        }
    }

    public static void onRender(DrawContext ctx) {
        dev.aurora.hud.HudLayout.beginFrame();
        for (Module m : MODULES) {
            if (m.isEnabled()) m.onRender(ctx);
        }
        dev.aurora.hud.HudLayout.editFrame(ctx);
    }
}
