package dev.aurora.module.impl;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Броня над панелью здоровья. */
public class ArmorHud extends Module {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public ArmorHud() {
        super("ArmorHud", "Armor pieces above the hotbar", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null) return;

        boolean any = false;
        for (EquipmentSlot s : SLOTS) if (!mc.player.getEquippedStack(s).isEmpty()) any = true;
        if (!any && !HudLayout.editing()) return;

        int w = SLOTS.length * 20 + 4;
        int h = 24;
        int[] pos = HudLayout.place("armor", mc.getWindow().getScaledWidth() / 2 - w / 2,
                mc.getWindow().getScaledHeight() - 92, w, h);
        int x = pos[0], y = pos[1];
        Render2D.panel(ctx, x, y, w, h, false);

        int ix = x + 4;
        for (EquipmentSlot s : SLOTS) {
            ItemStack stack = mc.player.getEquippedStack(s);
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, ix, y + 4);
                ctx.drawStackOverlay(mc.textRenderer, stack, ix, y + 4);
            }
            ix += 20;
        }
    }
}
