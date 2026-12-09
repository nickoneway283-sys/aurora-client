package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;

/** Список включённых функций с назначенными клавишами (панель «Keybinds»). */
public class Keybinds extends Module {
    private final Animation height = new Animation(0, 14);
    private final Animation alpha = new Animation(0, 12);

    public Keybinds() {
        super("Keybinds", "Список включённых функций и их клавиш", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        List<String[]> rows = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m.isEnabled() && m.bind != org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) rows.add(new String[]{m.name, m.getBindName()});
        }
        if (rows.isEmpty() && HudLayout.editing()) rows.add(new String[]{"Example", "C"});
        alpha.setTarget(rows.isEmpty() ? 0f : 1f);
        float a = alpha.get();
        if (rows.isEmpty() && a < 0.02f) return;

        final int head = 20, rowH = 14, pad = 8;
        int w = Render2D.textWidth("Keybinds") + 40;
        for (String[] r : rows) w = Math.max(w, pad + Render2D.textWidth(r[0]) + 18 + Render2D.textWidth(r[1]) + pad);
        w = Math.max(w, 100);
        height.setTarget(head + rows.size() * rowH + 6);
        int h = Math.max(head, Math.round(height.get()));

        int[] pos = HudLayout.place("keybinds", 6, 70, w, h);
        int x = pos[0], y = pos[1];
        Render2D.roundRect(ctx, x, y, w, h, 7, Render2D.mulAlpha(0xF50A0A0D, a));
        Render2D.text(ctx, "Keybinds", x + pad, y + 6, Render2D.mulAlpha(Theme.TEXT, a));
        // иконка клавиатуры
        int ix = x + w - pad - 11, iy = y + 7;
        Render2D.roundOutline(ctx, ix, iy, 11, 7, 2, Render2D.mulAlpha(Theme.accent(0f), a));
        ctx.fill(ix + 2, iy + 2, ix + 9, iy + 3, Render2D.mulAlpha(Theme.accent(0f), a));
        ctx.fill(ix + 3, iy + 4, ix + 8, iy + 5, Render2D.mulAlpha(Theme.accent(0f), a));

        int cy = y + head;
        for (String[] r : rows) {
            if (cy + rowH > y + h + 2) break;
            Render2D.text(ctx, r[0], x + pad, cy + 3, Render2D.mulAlpha(Theme.DIM, a));
            Render2D.text(ctx, r[1], x + w - pad - Render2D.textWidth(r[1]), cy + 3, Render2D.mulAlpha(Theme.accent(0.3f), a));
            cy += rowH;
        }
    }
}
