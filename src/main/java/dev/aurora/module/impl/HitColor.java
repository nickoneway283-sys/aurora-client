package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.Targeting;
import dev.aurora.render.Animation;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;

/** Вспышка выбранного цвета на цели при попадании (рамка хитбокса, не окраска модели). */
public class HitColor extends Module {
    private final Setting.Num power = add(new Setting.Num("Intensity", 1.0, 0.3, 1.0, 0.1));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", false));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFF3B3B));

    private final Animation flash = new Animation(0, 9);
    private LivingEntity last;

    public HitColor() {
        super("HitColor", "Цветная вспышка на цели при ударе", Category.WORLD, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onTick() {
        if (Targeting.justHit() && Targeting.get() != null) {
            last = Targeting.get();
            flash.snap(1f);
        }
        flash.setTarget(0f);
    }

    @Override
    public void onRender(DrawContext ctx) {
        float a = flash.get();
        if (a < 0.03f || last == null || last.isRemoved()) return;
        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;
        int col = Colors.of(theme, color, 0f);
        Box b = last.getBoundingBox().offset(last.getLerpedPos(td).subtract(new Vec3d(last.getX(), last.getY(), last.getZ())));
        Overlay.box(ctx, b.expand(0.02), Render2D.mulAlpha(col, a * (float) power.get()));
        Overlay.box(ctx, b.expand(0.08 * a), Render2D.mulAlpha(col, a * 0.5f * (float) power.get()));
    }
}
