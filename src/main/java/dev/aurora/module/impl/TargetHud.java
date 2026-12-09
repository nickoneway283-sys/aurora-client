package dev.aurora.module.impl;

import java.util.Locale;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/** Плашка с именем и здоровьем существа, на которое вы смотрите. 3 стиля. */
public class TargetHud extends Module {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2", "3"));
    private final Setting.Bool armor = add(new Setting.Bool("Show armor", true));

    private final Animation hp = new Animation(1, 10);
    private LivingEntity target;
    private long lastSeen;

    public TargetHud() {
        super("TargetHud", "Health of the entity you look at", Category.HUD, true);
    }

    @Override
    public void onTick() {
        Entity e = mc.targetedEntity;
        long now = System.currentTimeMillis();
        if (e instanceof LivingEntity le && le != mc.player) {
            target = le;
            lastSeen = now;
        }
        if (target != null && (target.isRemoved() || now - lastSeen > 4000)) target = null;
    }

    @Override
    public void onRender(DrawContext ctx) {
        LivingEntity shown = target;
        if (shown == null && HudLayout.editing()) shown = mc.player; // превью для перетаскивания
        if (shown == null) return;

        Theme t = Theme.current();
        String name = shown.getName().getString();
        float max = Math.max(1f, shown.getMaxHealth());
        float cur = Math.max(0f, shown.getHealth());
        hp.setTarget(Math.min(1f, cur / max));
        float p = hp.get();
        String hpText = String.format(Locale.ROOT, "%.1f", cur + shown.getAbsorptionAmount());
        int barColor = Render2D.lerp(Theme.RED, Theme.GREEN, p);

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int st = style.index();

        if (st == 2) { // 3: компактная «таблетка»
            int w = Render2D.textWidth(name) + Render2D.textWidth(hpText) + 26;
            int[] pos = HudLayout.place("target", sw / 2 + 24, sh / 2 + 18, w, 18);
            Render2D.panel(ctx, pos[0], pos[1], w, 18, false);
            Render2D.roundRect(ctx, pos[0] + 5, pos[1] + 6, 6, 6, 3, barColor);
            Render2D.text(ctx, name, pos[0] + 15, pos[1] + 5, Theme.TEXT);
            Render2D.text(ctx, hpText, pos[0] + w - 6 - Render2D.textWidth(hpText), pos[1] + 5, Theme.DIM);
            return;
        }

        boolean withArmor = st == 1 && armor.get();
        int w = Math.max(120, Render2D.textWidth(name) + 50);
        int h = withArmor ? 44 : 30;
        int[] pos = HudLayout.place("target", sw / 2 + 24, sh / 2 + 18, w, h);
        int x = pos[0], y = pos[1];
        Render2D.panel(ctx, x, y, w, h, false);

        Render2D.text(ctx, name, x + 8, y + 6, Theme.TEXT);
        Render2D.text(ctx, hpText, x + w - 8 - Render2D.textWidth(hpText), y + 6, Theme.DIM);

        int bx = x + 8, by = y + 19, bw = w - 16;
        Render2D.roundRect(ctx, bx, by, bw, 4, 2, 0x40FFFFFF);
        int fw = (int) (bw * p);
        if (fw > 0) Render2D.roundRectGradient(ctx, bx, by, Math.max(fw, 3), 4, 2, barColor, Theme.accent(0f), true);

        if (withArmor) {
            int ix = x + 8;
            for (EquipmentSlot s : SLOTS) {
                ItemStack stack = shown.getEquippedStack(s);
                if (!stack.isEmpty()) ctx.drawItem(stack, ix, y + 26);
                ix += 18;
            }
        }
    }
}
