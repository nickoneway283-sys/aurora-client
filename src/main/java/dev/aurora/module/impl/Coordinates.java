package dev.aurora.module.impl;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Чип с координатами под ватермаркой (по желанию — пересчёт в Незер/Верхний мир). */
public class Coordinates extends Module {
    private final Setting.Bool convert = add(new Setting.Bool("Dimension conversion", false));

    public Coordinates() {
        super("Coordinates", "Ваши координаты под ватермаркой", Category.INFO, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null || mc.world == null) return;
        int x = MathHelper.floor(mc.player.getX());
        int y = MathHelper.floor(mc.player.getY());
        int z = MathHelper.floor(mc.player.getZ());

        String text = x + " " + y + " " + z;
        if (convert.get()) {
            if (mc.world.getRegistryKey() == World.OVERWORLD) text += "  >  " + (x / 8) + " " + (z / 8);
            else if (mc.world.getRegistryKey() == World.NETHER) text += "  >  " + (x * 8) + " " + (z * 8);
        }
        int[] p = HudLayout.place("coords", (mc.getWindow().getScaledWidth() - Render2D.badgeWidth(text)) / 2, 30, Render2D.badgeWidth(text), 16);
        Render2D.badgeChip(ctx, p[0], p[1], text, Theme.accent(0.3f));
    }
}
