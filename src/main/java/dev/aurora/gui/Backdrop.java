package dev.aurora.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;

/** Анимированный градиентный фон с падающими частицами для главного меню и AltManager. */
public final class Backdrop {
    private static final class P {
        float x, y, vx, vy, size;
        int a;
    }

    private final List<P> ps = new ArrayList<>();
    private final Random rnd = new Random();

    public Backdrop(int w, int h) {
        for (int i = 0; i < 50; i++) {
            P p = new P();
            reset(p, w, h);
            p.y = rnd.nextFloat() * h;
            ps.add(p);
        }
    }

    private void reset(P p, int w, int h) {
        p.x = rnd.nextFloat() * w;
        p.y = -10;
        p.vx = (rnd.nextFloat() - 0.5f) * 0.4f;
        p.vy = rnd.nextFloat() * 0.4f + 0.2f;
        p.size = rnd.nextFloat() * 2 + 1;
        p.a = rnd.nextInt(100) + 50;
    }

    public void draw(DrawContext ctx, int w, int h, boolean particles) {
        double t = (System.currentTimeMillis() % 10000L) / 10000.0 * Math.PI * 2;
        int top = Render2D.lerp(0xFF12101A, Theme.accent(0f), 0.10f + 0.04f * (float) Math.sin(t));
        int bot = Render2D.lerp(0xFF0A0810, Theme.accent(0.5f), 0.10f + 0.04f * (float) Math.cos(t));
        ctx.fillGradient(0, 0, w, h, top, bot);
        ctx.fill(0, 0, w, h, 0x78000000);
        if (!particles) return;
        for (P p : ps) {
            p.x += p.vx;
            p.y += p.vy;
            if (p.y > h + 10 || p.x < -10 || p.x > w + 10) reset(p, w, h);
            int s = Math.max(1, (int) p.size);
            ctx.fill((int) p.x, (int) p.y, (int) p.x + s, (int) p.y + s, Render2D.alpha(Theme.accent(0.2f), p.a));
        }
    }
}
