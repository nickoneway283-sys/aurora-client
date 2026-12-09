package dev.aurora.module.impl;

import java.util.Locale;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;

/** Чип со скоростью (блоков в секунду) под координатами. */
public class Info extends Module {
    private final Setting.Bool bps = add(new Setting.Bool("BPS", true));

    private double lastX, lastZ, speed;

    public Info() {
        super("Info", "Скорость в блоках в секунду", Category.INFO, true);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        double dx = mc.player.getX() - lastX;
        double dz = mc.player.getZ() - lastZ;
        speed += (Math.sqrt(dx * dx + dz * dz) * 20.0 - speed) * 0.3;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (!bps.get()) return;
        String text = String.format(Locale.ROOT, "%.2f bps", speed);
        int[] p = HudLayout.place("bps", (mc.getWindow().getScaledWidth() - Render2D.badgeWidth(text)) / 2, 50, Render2D.badgeWidth(text), 16);
        Render2D.badgeChip(ctx, p[0], p[1], text, Theme.accent(0.9f));
    }
}
