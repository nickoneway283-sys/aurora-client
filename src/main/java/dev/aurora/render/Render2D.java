package dev.aurora.render;

import java.util.List;

import dev.aurora.module.impl.Interface;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** 2D-примитивы поверх DrawContext: скруглённые прямоугольники, градиенты, тени, текст. */
public final class Render2D {
    private Render2D() {}

    private static TextRenderer tr() {
        return MinecraftClient.getInstance().textRenderer;
    }

    // ───────────────────────── цвета ─────────────────────────

    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
    }

    public static int mulAlpha(int color, float m) {
        return alpha(color, (int) (((color >>> 24) & 255) * Math.max(0f, Math.min(1f, m))));
    }

    private static int ch(int c, int shift) {
        return (c >>> shift) & 255;
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (ch(c1, 24) + (ch(c2, 24) - ch(c1, 24)) * t);
        int r = (int) (ch(c1, 16) + (ch(c2, 16) - ch(c1, 16)) * t);
        int g = (int) (ch(c1, 8) + (ch(c2, 8) - ch(c1, 8)) * t);
        int b = (int) (ch(c1, 0) + (ch(c2, 0) - ch(c1, 0)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    // ───────────────────────── формы ─────────────────────────

    /** Сдвиг строки/столбца внутрь для скруглённого угла. pos — позиция в [0,len). */
    private static int inset(int r, int pos, int len) {
        if (r <= 0) return 0;
        double d;
        if (pos < r) d = r - pos - 0.5;
        else if (pos >= len - r) d = pos - (len - r) + 0.5;
        else return 0;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
    }

    private static int clampR(int r, int w, int h) {
        return Math.max(0, Math.min(r, Math.min(w, h) / 2));
    }

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = clampR(r, w, h);
        if (r == 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i, h);
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
        }
    }

    public static void roundRectGradient(DrawContext c, int x, int y, int w, int h, int r,
                                         int c1, int c2, boolean horizontal) {
        if (w <= 0 || h <= 0) return;
        r = clampR(r, w, h);
        if (horizontal) {
            for (int i = 0; i < w; i++) {
                int in = inset(r, i, w);
                c.fill(x + i, y + in, x + i + 1, y + h - in, lerp(c1, c2, w <= 1 ? 0 : i / (float) (w - 1)));
            }
        } else {
            for (int i = 0; i < h; i++) {
                int in = inset(r, i, h);
                c.fill(x + in, y + i, x + w - in, y + i + 1, lerp(c1, c2, h <= 1 ? 0 : i / (float) (h - 1)));
            }
        }
    }

    public static void gradientH(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            c.fill(x + i, y, x + i + 1, y + h, lerp(c1, c2, w <= 1 ? 0 : i / (float) (w - 1)));
        }
    }

    public static void roundOutline(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 2 || h <= 2) return;
        r = clampR(r, w, h);
        int t0 = inset(r, 0, h);
        c.fill(x + t0, y, x + w - t0, y + 1, color);
        c.fill(x + t0, y + h - 1, x + w - t0, y + h, color);
        for (int i = 1; i < h - 1; i++) {
            int in = inset(r, i, h);
            int inner = inset(Math.max(0, r - 1), i - 1, h - 2) + 1;
            int end = Math.max(in + 1, inner);
            c.fill(x + in, y + i, x + end, y + i + 1, color);
            c.fill(x + w - end, y + i, x + w - in, y + i + 1, color);
        }
    }

    /** Мягкая тень из нескольких слоёв растущих полупрозрачных прямоугольников. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, int color, int spread) {
        for (int i = spread; i >= 1; i--) {
            int a = Math.max(2, (int) (18f * (spread - i + 1) / spread));
            roundRect(c, x - i, y - i, w + i * 2, h + i * 2, r + i, alpha(color, a));
        }
    }

    // ───────────────────────── текст ─────────────────────────

    public static int textWidth(String s) {
        return tr().getWidth(s);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(tr(), s, x, y, color, true);
    }

    public static void textCentered(DrawContext c, String s, int cx, int y, int color) {
        text(c, s, cx - textWidth(s) / 2, y, color);
    }

    /** Текст с градиентом по символам (анимированный акцент). Возвращает ширину. */
    public static int gradientText(DrawContext c, String s, int x, int y, float phase) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            c.drawText(tr(), ch, cx, y, Theme.accent(phase + i * 0.15f), true);
            cx += tr().getWidth(ch);
        }
        return cx - x;
    }

    // ───────────────────────── HUD-панели ─────────────────────────

    /** Стандартная HUD-панель в стиле текущей темы. */
    public static void panel(DrawContext c, int x, int y, int w, int h, boolean accentLine) {
        Theme t = Theme.current();
        int r = t.radius;
        if (Interface.shadows) shadow(c, x, y, w, h, r, 0xFF000000, 5);
        roundRect(c, x, y, w, h, r, t.hudBg);
        if (t.outline) roundOutline(c, x, y, w, h, r, alpha(t.a, 170));
        if (accentLine && w > r * 2 + 2) {
            gradientH(c, x + r, y, w - r * 2, 1, Theme.accent(0f), Theme.accent(1.6f));
        }
    }

    /** Строка «ЛЕЙБЛ значение | ЛЕЙБЛ значение». items: {label, value}. */
    public static int rowWidth(List<String[]> items) {
        int w = 0;
        for (int i = 0; i < items.size(); i++) {
            String[] it = items.get(i);
            w += textWidth(it[0] + " " + it[1]);
            if (i < items.size() - 1) w += textWidth(" | ");
        }
        return w;
    }

    public static void row(DrawContext c, int x, int y, List<String[]> items) {
        int cx = x;
        for (int i = 0; i < items.size(); i++) {
            String[] it = items.get(i);
            text(c, it[0], cx, y, Theme.accent(i * 0.6f));
            cx += textWidth(it[0] + " ");
            text(c, it[1], cx, y, Theme.TEXT);
            cx += textWidth(it[1]);
            if (i < items.size() - 1) {
                text(c, " | ", cx, y, Theme.DIM_DARK);
                cx += textWidth(" | ");
            }
        }
    }
}
