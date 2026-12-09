package dev.aurora.render;

import net.minecraft.client.gui.DrawContext;

/** Линии 1 px для экранных (спроецированных) эффектов. */
public final class Draw {
    private Draw() {}

    public static void line(DrawContext c, float x1, float y1, float x2, float y2, int color, boolean dotted) {
        if (Math.abs(x1) > 5000 || Math.abs(y1) > 5000 || Math.abs(x2) > 5000 || Math.abs(y2) > 5000) return;
        float dx = x2 - x1, dy = y2 - y1;
        int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
        if (steps <= 0) {
            c.fill((int) x1, (int) y1, (int) x1 + 1, (int) y1 + 1, color);
            return;
        }
        steps = Math.min(steps, 700);
        for (int i = 0; i <= steps; i++) {
            if (dotted && (i % 4) >= 2) continue;
            int px = (int) (x1 + dx * i / steps);
            int py = (int) (y1 + dy * i / steps);
            c.fill(px, py, px + 1, py + 1, color);
        }
    }

    public static void dot(DrawContext c, float x, float y, int r, int color) {
        if (Math.abs(x) > 5000 || Math.abs(y) > 5000) return;
        c.fill((int) x - r, (int) y - r, (int) x + r + 1, (int) y + r + 1, color);
    }
}
