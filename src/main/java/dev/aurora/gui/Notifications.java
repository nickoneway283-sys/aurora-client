package dev.aurora.gui;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Всплывающие уведомления справа снизу (включение/выключение модулей). */
public final class Notifications {
    private static final long LIFE_MS = 2600;
    private static final List<Entry> LIST = new ArrayList<>();

    private Notifications() {}

    private static final class Entry {
        final String text;
        final boolean good;
        final long created = System.currentTimeMillis();
        final Animation anim = new Animation(0, 12);
        boolean leaving;

        Entry(String text, boolean good) {
            this.text = text;
            this.good = good;
            anim.setTarget(1);
        }
    }

    public static boolean muted;

    public static void push(String text, boolean good) {
        if (muted) return;
        LIST.add(new Entry(text, good));
        if (LIST.size() > 6) LIST.remove(0);
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();

        float y = sh - 40;
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Entry e = LIST.get(i);
            long age = now - e.created;
            if (age > LIFE_MS && !e.leaving) {
                e.leaving = true;
                e.anim.setTarget(0);
            }
            float a = e.anim.get();
            if (e.leaving && a <= 0.001f) {
                LIST.remove(i);
                continue;
            }

            int w = Render2D.textWidth(e.text) + 26;
            int h = 20;
            y -= (h + 4) * a;
            int x = (int) (sw - (w + 8) * a);
            int iy = (int) y;

            Render2D.panel(ctx, x, iy, w, h, false);
            Render2D.roundRect(ctx, x + 7, iy + 7, 6, 6, 3, e.good ? Theme.GREEN : Theme.RED);
            Render2D.text(ctx, e.text, x + 18, iy + 6, Theme.TEXT);

            float p = Math.max(0f, 1f - age / (float) LIFE_MS);
            int bw = (int) ((w - 8) * p);
            if (bw > 0) Render2D.gradientH(ctx, x + 4, iy + h - 2, bw, 1, Theme.accent(0f), Theme.accent(1.6f));
        }
    }
}
