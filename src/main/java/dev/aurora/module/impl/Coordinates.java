package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Координаты в левом нижнем углу (+ пересчёт Верхний мир ↔ Незер). */
public class Coordinates extends Module {
    private final Setting.Bool convert = add(new Setting.Bool("Dimension conversion", true));

    public Coordinates() {
        super("Coordinates", "XYZ in the bottom-left", Category.INFO, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null || mc.world == null) return;
        int x = MathHelper.floor(mc.player.getX());
        int y = MathHelper.floor(mc.player.getY());
        int z = MathHelper.floor(mc.player.getZ());

        List<String[]> items = new ArrayList<>();
        items.add(new String[]{"XYZ", x + " " + y + " " + z});
        if (convert.get()) {
            if (mc.world.getRegistryKey() == World.OVERWORLD) {
                items.add(new String[]{"Nether", (x / 8) + " " + (z / 8)});
            } else if (mc.world.getRegistryKey() == World.NETHER) {
                items.add(new String[]{"Overworld", (x * 8) + " " + (z * 8)});
            }
        }

        int w = Render2D.rowWidth(items) + 12;
        int h = 16;
        int px = 6;
        int py = mc.getWindow().getScaledHeight() - h - 6;
        Render2D.panel(ctx, px, py, w, h, false);
        Render2D.row(ctx, px + 6, py + 4, items);
    }
}
