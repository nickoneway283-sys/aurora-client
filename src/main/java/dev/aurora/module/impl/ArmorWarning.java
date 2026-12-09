package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Предупреждение по центру экрана, когда броня скоро сломается. */
public class ArmorWarning extends Module {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final Setting.Num threshold = add(new Setting.Num("Warn below %", 15, 3, 50, 1));
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2"));

    public ArmorWarning() {
        super("ArmorWarning", "Предупреждает, что броня скоро сломается", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null) return;
        List<ItemStack> low = new ArrayList<>();
        for (EquipmentSlot s : SLOTS) {
            ItemStack st = mc.player.getEquippedStack(s);
            int max = st.getMaxDamage();
            if (st.isEmpty() || max <= 0) continue;
            double left = (max - st.getDamage()) * 100.0 / max;
            if (left <= threshold.get()) low.add(st);
        }
        if (low.isEmpty() && !HudLayout.editing()) return;

        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 220.0);
        int red = Render2D.mulAlpha(Theme.RED, pulse);
        String msg = "Armor is about to break!";
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int itemsW = low.size() * 20;
        int w = Render2D.textWidth(msg) + 20 + (itemsW > 0 ? itemsW + 6 : 0);
        int h = style.index() == 0 ? 24 : 16;
        int[] p = HudLayout.place("armorwarning", sw / 2 - w / 2, sh / 2 - 70, w, h);

        if (style.index() == 0) Render2D.panel(ctx, p[0], p[1], w, h, false);
        int tx = p[0] + 10;
        Render2D.text(ctx, msg, tx, p[1] + (h - 8) / 2, red);
        int ix = tx + Render2D.textWidth(msg) + 6;
        for (ItemStack st : low) {
            ctx.drawItem(st, ix, p[1] + (h - 16) / 2);
            ix += 20;
        }
    }
}
