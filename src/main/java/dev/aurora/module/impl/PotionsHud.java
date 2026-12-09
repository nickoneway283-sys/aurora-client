package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

/** Список активных эффектов под ватермаркой. */
public class PotionsHud extends Module {
    public PotionsHud() {
        super("Potions", "Список активных эффектов", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null || mc.player.getStatusEffects().isEmpty()) return;

        List<String> names = new ArrayList<>();
        List<String> times = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int maxName = 0, maxTime = 0;

        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            if (!e.shouldShowIcon()) continue;
            String n = e.getEffectType().value().getName().getString();
            if (e.getAmplifier() > 0) n += " " + (e.getAmplifier() + 1);
            String t;
            if (e.isInfinite()) {
                t = "inf";
            } else {
                int sec = e.getDuration() / 20;
                t = String.format("%d:%02d", sec / 60, sec % 60);
            }
            names.add(n);
            times.add(t);
            colors.add(Render2D.lerp(0xFF000000 | e.getEffectType().value().getColor(), 0xFFFFFFFF, 0.45f));
            maxName = Math.max(maxName, Render2D.textWidth(n));
            maxTime = Math.max(maxTime, Render2D.textWidth(t));
        }

        int rowH = 12;
        int w = maxName + maxTime + 24;
        int h = names.size() * rowH + 6;
        int[] pos = HudLayout.place("potions", 6, 68, w, h);
        int x = pos[0], y = pos[1];
        Render2D.panel(ctx, x, y, w, h, false);

        for (int i = 0; i < names.size(); i++) {
            int ry = y + 4 + i * rowH;
            Render2D.text(ctx, names.get(i), x + 6, ry, colors.get(i));
            Render2D.text(ctx, times.get(i), x + w - 6 - Render2D.textWidth(times.get(i)), ry, Theme.DIM);
        }
    }
}
