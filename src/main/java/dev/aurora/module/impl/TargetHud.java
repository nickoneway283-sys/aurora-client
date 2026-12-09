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
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/** Плашка с именем и здоровьем существа, на которое вы смотрите. 3 стиля. */
public class TargetHud extends Module {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2", "3", "4", "5"));
    private final Setting.Bool armor = add(new Setting.Bool("Show armor", true));

    private final Animation hp = new Animation(1, 10);
    private final Animation open = new Animation(0, 14);
    private LivingEntity lastShown;

    public TargetHud() {
        super("TargetHud", "Здоровье существа, на которое вы смотрите", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        LivingEntity shown = dev.aurora.module.Targeting.get();
        if (shown == null && HudLayout.editing()) shown = mc.player; // превью для перетаскивания
        open.setTarget(shown != null && style.index() >= 3 ? 1f : 0f);
        float oa = open.get();
        if (shown != null) lastShown = shown;
        else if (style.index() >= 3 && oa > 0.02f && lastShown != null && !lastShown.isRemoved()) shown = lastShown;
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

        if (st >= 3) {
            drawBig(ctx, shown, st, p, oa, cur, max, name, hpText, sw, sh);
            return;
        }

        if (st == 2) { // 3: компактная «таблетка»
            int w = Render2D.textWidth(name) + Render2D.textWidth(hpText) + 26;
            int[] pos = HudLayout.place("target", sw / 2 - w / 2, sh - 110, w, 18);
            Render2D.panel(ctx, pos[0], pos[1], w, 18, false);
            Render2D.roundRect(ctx, pos[0] + 5, pos[1] + 6, 6, 6, 3, barColor);
            Render2D.text(ctx, name, pos[0] + 15, pos[1] + 5, Theme.TEXT);
            Render2D.text(ctx, hpText, pos[0] + w - 6 - Render2D.textWidth(hpText), pos[1] + 5, Theme.DIM);
            return;
        }

        boolean withArmor = st == 1 && armor.get();
        int w = Math.max(120, Render2D.textWidth(name) + 50);
        int h = withArmor ? 44 : 30;
        int[] pos = HudLayout.place("target", sw / 2 - w / 2, sh - 110, w, h);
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

    /** Стили 4 и 5: аватар, имя, HP и полоса здоровья; плавное появление масштабом. */
    private void drawBig(DrawContext ctx, LivingEntity e, int st, float p, float oa, float cur, float max,
                         String name, String hpText, int sw, int sh) {
        int w = st == 3 ? 150 : 132;
        int h = st == 3 ? 50 : 52;
        int[] pos = HudLayout.place("target", sw / 2 - w / 2, sh - 110, w, h);
        int x = pos[0], y = pos[1];
        float sc = Math.max(0.01f, oa);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + w / 2f, y + h / 2f);
        ctx.getMatrices().scale(sc, sc);
        ctx.getMatrices().translate(-(x + w / 2f), -(y + h / 2f));

        int bg = st == 3 ? 0xD91E1E1E : 0xF20F0F0F;
        if (Interface.shadows) Render2D.shadow(ctx, x, y, w, h, 6, 0xFF000000, 4);
        Render2D.roundRect(ctx, x, y, w, h, 6, bg);

        int av = st == 3 ? 34 : 28;
        int ax = x + 7, ay = st == 3 ? y + 7 : y + 7;
        Render2D.roundRectGradient(ctx, ax, ay, av, av, 5, Theme.accent(0f), Theme.accent(0.5f), false);
        String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        Render2D.textCentered(ctx, ini, ax + av / 2, ay + av / 2 - 4, 0xFF14101C);

        int tx = ax + av + 8;
        int maxW = w - (tx - x) - 8;
        String shownName = name;
        while (shownName.length() > 1 && Render2D.textWidth(shownName) > maxW) shownName = shownName.substring(0, shownName.length() - 1);
        Render2D.text(ctx, shownName, tx, ay + 2, Theme.TEXT);
        if (st == 3) {
            Render2D.text(ctx, (int) cur + "hp", tx, ay + 16, Render2D.alpha(0xFFFFFFFF, 90));
        } else {
            Render2D.text(ctx, "HP: " + hpText, tx, ay + 14, Theme.DIM);
        }

        if (st == 4 && armor.get()) {
            int ix = tx;
            for (EquipmentSlot s : SLOTS) {
                ItemStack stack = e.getEquippedStack(s);
                if (!stack.isEmpty()) ctx.drawItem(stack, ix, y + h - 27);
                ix += 14;
            }
        }

        int bx = x + 7, bw = w - 14, by = y + h - 11;
        if (st == 4) Render2D.roundRect(ctx, bx, by, bw, 5, 2, 0x30FFFFFF);
        int fw = (int) (bw * p);
        if (fw > 0) {
            if (st == 3) Render2D.roundRect(ctx, bx, by, Math.max(fw, 3), 5, 2, Theme.accent(0.2f));
            else Render2D.roundRectGradient(ctx, bx, by, Math.max(fw, 3), 5, 2, Render2D.lerp(Theme.RED, Theme.GREEN, p), Theme.accent(0f), true);
        }
        ctx.getMatrices().popMatrix();
    }
}
