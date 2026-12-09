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
        thickLine3(c, a, b, color, 1f);
    }

    /** Линия в мире с обрезкой по камере и экрану; width — толщина в пикселях. */
    public static void thickLine3(DrawContext c, Vec3d a, Vec3d b, int color, float width) {
        float[] s = Projection.segment(a, b);
        if (s != null) screenLine(c, s[0], s[1], s[2], s[3], color, width);
    }

    /** Экранная линия, обрезанная по границам экрана (алгоритм Лианга — Барски). */
    public static void screenLine(DrawContext c, float x1, float y1, float x2, float y2, int color, float width) {
        var win = net.minecraft.client.MinecraftClient.getInstance().getWindow();
        float xmin = -8, ymin = -8, xmax = win.getScaledWidth() + 8, ymax = win.getScaledHeight() + 8;
        float dx = x2 - x1, dy = y2 - y1, t0 = 0, t1 = 1;
        float[] pp = {-dx, dx, -dy, dy};
        float[] qq = {x1 - xmin, xmax - x1, y1 - ymin, ymax - y1};
        for (int i = 0; i < 4; i++) {
            if (pp[i] == 0) {
                if (qq[i] < 0) return;
            } else {
                float t = qq[i] / pp[i];
                if (pp[i] < 0) { if (t > t1) return; if (t > t0) t0 = t; }
                else { if (t < t0) return; if (t < t1) t1 = t; }
            }
        }
        float ax = x1 + t0 * dx, ay = y1 + t0 * dy, bx = x1 + t1 * dx, by = y1 + t1 * dy;
        Draw.line(c, ax, ay, bx, by, color, false);
        int n = Math.round(width);
        if (n >= 2) Draw.line(c, ax, ay + 1, bx, by + 1, color, false);
        if (n >= 3) Draw.line(c, ax + 1, ay, bx + 1, by, color, false);
        if (n >= 4) Draw.line(c, ax - 1, ay - 1, bx - 1, by - 1, color, false);
    }

    /** Заливка выпуклого/простого многоугольника построчно (чётно-нечётное правило). */
    public static void fillPoly(DrawContext c, float[][] p, int color) {
        if (p == null || p.length < 3) return;
        var win = net.minecraft.client.MinecraftClient.getInstance().getWindow();
        int sw = win.getScaledWidth(), sh = win.getScaledHeight();
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float[] q : p) { minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]); }
        int y0 = Math.max(0, (int) Math.floor(minY)), y1 = Math.min(sh, (int) Math.ceil(maxY));
        float[] xs = new float[p.length];
        for (int y = y0; y < y1; y++) {
            float yc = y + 0.5f;
            int n = 0;
            for (int i = 0; i < p.length; i++) {
                float[] a = p[i], b = p[(i + 1) % p.length];
                if ((a[1] <= yc && b[1] > yc) || (b[1] <= yc && a[1] > yc)) {
                    xs[n++] = a[0] + (yc - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
                }
            }
            java.util.Arrays.sort(xs, 0, n);
            for (int i = 0; i + 1 < n; i += 2) {
                int xa = Math.max(0, (int) xs[i]), xb = Math.min(sw, (int) xs[i + 1]);
                if (xb > xa) c.fill(xa, y, xb, y + 1, color);
            }
        }
    }

    public static void fillPolygon3(DrawContext c, java.util.List<Vec3d> pts, int color) {
        fillPoly(c, Projection.polygon(pts), color);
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
