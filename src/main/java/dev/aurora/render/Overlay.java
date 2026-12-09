package dev.aurora.render;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Рисование мировых фигур поверх экрана (через Projection). Вызывать после Projection.begin(). */
public final class Overlay {
    private Overlay() {}

    public static void ring(DrawContext c, Vec3d center, double r, int color, int segs) {
        float[] prev = null;
        for (int i = 0; i <= segs; i++) {
            double a = Math.PI * 2 * i / segs;
            float[] p = Projection.project(center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (p != null && prev != null) Draw.line(c, prev[0], prev[1], p[0], p[1], color, false);
            prev = p;
        }
    }

    public static void line3(DrawContext c, Vec3d a, Vec3d b, int color) {
        float[] p = Projection.project(a), q = Projection.project(b);
        if (p != null && q != null) Draw.line(c, p[0], p[1], q[0], q[1], color, false);
    }

    /** 12 рёбер параллелепипеда. */
    public static void box(DrawContext c, Box b, int color) {
        Vec3d[] v = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            v[i] = new Vec3d((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
        }
        int[][] e = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : e) line3(c, v[ed[0]], v[ed[1]], color);
    }

    public static void diamond(DrawContext c, float x, float y, int r, int color) {
        if (Math.abs(x) > 5000 || Math.abs(y) > 5000) return;
        for (int dy = -r; dy <= r; dy++) {
            int w = r - Math.abs(dy);
            c.fill((int) x - w, (int) y + dy, (int) x + w + 1, (int) y + dy + 1, color);
        }
    }

    /** Пиксельный спрайт: '#' — основной цвет, 'o' — тёмный, остальное прозрачно. */
    public static void sprite(DrawContext c, String[] rows, float cx, float cy, int cell, int color, int dark) {
        if (Math.abs(cx) > 5000 || Math.abs(cy) > 5000) return;
        int h = rows.length, w = rows[0].length();
        int x0 = (int) cx - w * cell / 2, y0 = (int) cy - h * cell / 2;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                char ch = rows[j].charAt(i);
                if (ch == '#') c.fill(x0 + i * cell, y0 + j * cell, x0 + (i + 1) * cell, y0 + (j + 1) * cell, color);
                else if (ch == 'o') c.fill(x0 + i * cell, y0 + j * cell, x0 + (i + 1) * cell, y0 + (j + 1) * cell, dark);
            }
        }
    }

    public static final String[] SKULL = {
            "..#######..",
            ".#########.",
            "###########",
            "##ooo#ooo##",
            "##ooo#ooo##",
            "###########",
            "#####o#####",
            ".#########.",
            "..#######..",
            "..#.#.#.#.."};
    public static final String[] HEART = {
            ".##.##.",
            "#######",
            "#######",
            ".#####.",
            "..###..",
            "...#..."};
    public static final String[] STAR = {
            "..#..",
            "..#..",
            "#####",
            "..#..",
            "..#.."};
}
