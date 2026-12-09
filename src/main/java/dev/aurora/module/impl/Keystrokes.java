package dev.aurora.module.impl;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;

/** Отображение WASD / пробел / ЛКМ / ПКМ слева по центру экрана. */
public class Keystrokes extends Module {
    private final Animation[] anims = new Animation[7];

    public Keystrokes() {
        super("Keystrokes", "Показ нажатых WASD, пробела и кнопок мыши", Category.HUD, true);
        for (int i = 0; i < anims.length; i++) anims[i] = new Animation(0, 18);
    }

    @Override
    public void onRender(DrawContext ctx) {
        final int s = 20, g = 2;
        int total = s * 3 + g * 2;
        int[] pos = HudLayout.place("keystrokes", 8, mc.getWindow().getScaledHeight() / 2 - 10,
                total, (s + g) * 2 + 14 + g + s);
        int x0 = pos[0];
        int y0 = pos[1];

        cell(ctx, 0, "W", x0 + s + g, y0, s, s, mc.options.forwardKey.isPressed());
        cell(ctx, 1, "A", x0, y0 + s + g, s, s, mc.options.leftKey.isPressed());
        cell(ctx, 2, "S", x0 + s + g, y0 + s + g, s, s, mc.options.backKey.isPressed());
        cell(ctx, 3, "D", x0 + (s + g) * 2, y0 + s + g, s, s, mc.options.rightKey.isPressed());

        cell(ctx, 4, "SPACE", x0, y0 + (s + g) * 2, total, 14, mc.options.jumpKey.isPressed());

        int bw = (total - g) / 2;
        int by = y0 + (s + g) * 2 + 14 + g;
        cell(ctx, 5, "LMB", x0, by, bw, s, mc.options.attackKey.isPressed());
        cell(ctx, 6, "RMB", x0 + bw + g, by, bw, s, mc.options.useKey.isPressed());
    }

    private void cell(DrawContext ctx, int idx, String label, int x, int y, int w, int h, boolean pressed) {
        Theme t = Theme.current();
        Animation an = anims[idx];
        an.setTarget(pressed ? 1 : 0);
        float a = an.get();

        int r = Math.max(2, t.radius - 2);
        int bg = Render2D.lerp(t.hudBg, Render2D.alpha(Theme.colorA(), 210), a);
        Render2D.roundRect(ctx, x, y, w, h, r, bg);
        if (t.outline) Render2D.roundOutline(ctx, x, y, w, h, r, Render2D.alpha(Theme.colorA(), 90 + (int) (120 * a)));

        int col = Render2D.lerp(Theme.DIM, Theme.TEXT, a);
        Render2D.textCentered(ctx, label, x + w / 2, y + (h - 9) / 2 + 1, col);
    }
}
