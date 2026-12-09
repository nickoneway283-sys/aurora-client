package dev.aurora.hud;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import dev.aurora.config.ConfigManager;
import dev.aurora.gui.ClickGuiScreen;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;

/** Позиции HUD-элементов: смещения от стандартного места + перетаскивание мышью в чате или в ClickGUI. */
public final class HudLayout {
    private static final Map<String, double[]> OFFSETS = new HashMap<>();
    private static final Map<String, int[]> BOUNDS = new LinkedHashMap<>();
    private static String dragging;
    private static boolean wasDown;
    private static double lastX, lastY;

    private HudLayout() {}

    public static Map<String, double[]> offsets() {
        return OFFSETS;
    }

    public static double[] offset(String id) {
        return OFFSETS.computeIfAbsent(id, k -> new double[2]);
    }

    public static void beginFrame() {
        BOUNDS.clear();
    }

    public static boolean editing() {
        var s = MinecraftClient.getInstance().currentScreen;
        return s instanceof ChatScreen || s instanceof ClickGuiScreen;
    }

    /** Возвращает итоговые координаты элемента (стандартные + смещение) и запоминает его границы. */
    public static int[] place(String id, int x, int y, int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        double[] o = offset(id);
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int px = Math.max(0, Math.min(Math.max(0, sw - w), x + (int) o[0]));
        int py = Math.max(0, Math.min(Math.max(0, sh - h), y + (int) o[1]));
        BOUNDS.put(id, new int[]{px, py, w, h});
        return new int[]{px, py};
    }

    /** Вызывается в конце кадра HUD: рамки редактирования и перетаскивание. */
    public static void editFrame(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!editing()) {
            dragging = null;
            wasDown = false;
            return;
        }
        long handle = mc.getWindow().getHandle();
        double[] xs = new double[1], ys = new double[1];
        GLFW.glfwGetCursorPos(handle, xs, ys);
        double mx = xs[0] * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth();
        double my = ys[0] * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        String hover = null;
        for (Map.Entry<String, int[]> e : BOUNDS.entrySet()) {
            int[] b = e.getValue();
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) hover = e.getKey();
        }

        if (down && !wasDown && hover != null && !ClickGuiScreen.overPanel(mx, my)) dragging = hover;
        if (down && dragging != null) {
            double[] o = offset(dragging);
            o[0] += mx - lastX;
            o[1] += my - lastY;
        }
        if (!down && dragging != null) {
            dragging = null;
            ConfigManager.save("autosave");
        }
        wasDown = down;
        lastX = mx;
        lastY = my;

        for (Map.Entry<String, int[]> e : BOUNDS.entrySet()) {
            int[] b = e.getValue();
            boolean active = e.getKey().equals(dragging) || (dragging == null && e.getKey().equals(hover)
                    && !ClickGuiScreen.overPanel(mx, my));
            int col = Render2D.alpha(Theme.accent(0f), active ? 230 : 90);
            ctx.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], col);
            ctx.fill(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, col);
            ctx.fill(b[0] - 1, b[1], b[0], b[1] + b[3], col);
            ctx.fill(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], col);
        }
    }
}
