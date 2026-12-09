package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/** Подсветка ломаемого блока: внутренний куб растёт по мере разрушения. */
public class BreakHighlight extends Module {
    private final Setting.Bool gradient = add(new Setting.Bool("Red to green", true));
    private final Setting.Bool percent = add(new Setting.Bool("Show percent", true));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFFFFFF));

    public BreakHighlight() {
        super("BreakHighlight", "Подсветка ломаемого блока с прогрессом", Category.WORLD, false);
        color.visible = () -> !gradient.get();
        theme.visible = () -> !gradient.get();
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.world == null || mc.interactionManager == null || !mc.interactionManager.isBreakingBlock()) return;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;

        BlockPos bp = hit.getBlockPos();
        VoxelShape shape = mc.world.getBlockState(bp).getOutlineShape(mc.world, bp);
        if (shape.isEmpty()) return;
        Box box = shape.getBoundingBox().offset(bp);

        float p = Math.max(0, Math.min(10, mc.interactionManager.getBlockBreakingProgress())) / 10f;
        int col = gradient.get() ? Render2D.lerp(Theme.RED, Theme.GREEN, p) : Colors.of(theme, color, 0f);

        Overlay.box(ctx, box.expand(0.002), Render2D.mulAlpha(col, 0.9f));
        Vec3d c = box.getCenter();
        double hx = (box.maxX - box.minX) / 2 * p, hy = (box.maxY - box.minY) / 2 * p, hz = (box.maxZ - box.minZ) / 2 * p;
        Overlay.box(ctx, new Box(c.x - hx, c.y - hy, c.z - hz, c.x + hx, c.y + hy, c.z + hz), Render2D.mulAlpha(col, 0.7f));

        if (percent.get()) {
            float[] s = Projection.project(c.add(0, (box.maxY - box.minY) / 2 + 0.25, 0));
            if (s != null) Render2D.textCentered(ctx, (int) (p * 100) + "%", (int) s[0], (int) s[1], Theme.TEXT);
        }
    }
}
