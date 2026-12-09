package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;

/** Цветная рамка вокруг блока, на который вы смотрите (ванильная рамка остаётся). */
public class BlockOutline extends Module {
    private final Setting.Bool pulse = add(new Setting.Bool("Pulse", true));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFFFFFF));

    public BlockOutline() {
        super("BlockOutline", "Цветная рамка блока, на который вы смотрите", Category.WORLD, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.world == null || !(mc.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return;
        if (!Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;

        BlockPos bp = hit.getBlockPos();
        VoxelShape shape = mc.world.getBlockState(bp).getOutlineShape(mc.world, bp);
        if (shape.isEmpty()) return;
        Box box = shape.getBoundingBox().offset(bp).expand(0.003);

        float a = pulse.get() ? 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 300.0) : 1f;
        Overlay.box(ctx, box, Render2D.mulAlpha(Colors.of(theme, color, 0f), a));
    }
}
