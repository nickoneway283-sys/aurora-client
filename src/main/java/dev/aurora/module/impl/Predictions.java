package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Draw;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Предсказание траектории брошенных предметов и выпавших вещей (перенесено из присланного Predictions:
 * 150 тиков симуляции, замедление 0.99 / 0.8 в воде, подпись «X.X сек.» в точке падения).
 */
public class Predictions extends Module {
    private final Setting.Num lineWidth = add(new Setting.Num("Толщина линии", 1.5, 1.0, 4.0, 0.5));
    private final Setting.ColorPick lineColor = add(new Setting.ColorPick("Цвет линии", 0xFFFFFFFF));

    private record ThrowablePoint(Vec3d position, int ticks, ItemStack icon) {}

    private final List<ThrowablePoint> points = new ArrayList<>();

    public Predictions() {
        super("Predictions", "Траектория брошенных предметов и время до падения", Category.WORLD, false);
    }

    static void ring(DrawContext ctx, Vec3d c, double radius, int color) {
        float[] prev = null;
        for (int i = 0; i <= 40; i++) {
            double a = Math.PI * 2 * i / 40;
            float[] p = Projection.project(c.add(Math.cos(a) * radius, 0.05, Math.sin(a) * radius));
            if (p != null && prev != null) Draw.line(ctx, prev[0], prev[1], p[0], p[1], color, false);
            prev = p;
        }
    }

    private static boolean isThrowable(Entity e) {
        EntityType<?> t = e.getType();
        return t == EntityType.ENDER_PEARL || t == EntityType.SNOWBALL || t == EntityType.EGG
                || t == EntityType.SPLASH_POTION || t == EntityType.LINGERING_POTION || t == EntityType.EXPERIENCE_BOTTLE;
    }

    private static ItemStack iconFor(Entity e) {
        EntityType<?> t = e.getType();
        if (t == EntityType.ENDER_PEARL) return Items.ENDER_PEARL.getDefaultStack();
        if (t == EntityType.SNOWBALL) return Items.SNOWBALL.getDefaultStack();
        if (t == EntityType.EGG) return Items.EGG.getDefaultStack();
        if (t == EntityType.LINGERING_POTION) return Items.LINGERING_POTION.getDefaultStack();
        if (t == EntityType.EXPERIENCE_BOTTLE) return Items.EXPERIENCE_BOTTLE.getDefaultStack();
        return Items.SPLASH_POTION.getDefaultStack();
    }

    private static double gravityFor(Entity e) {
        EntityType<?> t = e.getType();
        if (t == EntityType.SPLASH_POTION || t == EntityType.LINGERING_POTION) return 0.05;
        if (t == EntityType.EXPERIENCE_BOTTLE) return 0.07;
        return 0.03;
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.world == null || mc.player == null) return;
        if (!Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;

        points.clear();
        int line = (lineColor.get() & 0xFFFFFF) | (165 << 24);

        for (Entity entity : mc.world.getEntities()) {
            boolean thrown = isThrowable(entity);
            boolean item = entity instanceof ItemEntity;
            if (!thrown && !item) continue;

            Vec3d motion = entity.getVelocity();
            Vec3d pos = new Vec3d(entity.getX(), entity.getY(), entity.getZ());
            Vec3d prevPos;
            int ticks = 0;
            ItemStack icon = thrown ? iconFor(entity) : ((ItemEntity) entity).getStack();
            double gravity = thrown ? gravityFor(entity) : 0.04;

            for (int i = 0; i < 150; i++) {
                prevPos = pos;
                pos = pos.add(motion);
                if (thrown) {
                    motion = entity.isTouchingWater() ? motion.multiply(0.8) : motion.multiply(0.99);
                    motion = new Vec3d(motion.x, motion.y - gravity, motion.z);
                } else {
                    motion = motion.multiply(0.99).subtract(0, 0.04, 0);
                }

                HitResult hit = mc.world.raycast(new RaycastContext(prevPos, pos,
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, entity));
                boolean isLast = hit.getType() == HitResult.Type.BLOCK;
                if (isLast) pos = ((BlockHitResult) hit).getPos();

                Overlay.thickLine3(ctx, prevPos, pos, line, (float) lineWidth.get());

                if (isLast || pos.y < -128) {
                    if (motion.lengthSquared() < 0.04) break;
                    points.add(new ThrowablePoint(pos, ticks, icon));
                    break;
                }
                ticks++;
            }
        }

        for (ThrowablePoint tp : points) {
            float[] pr = Projection.project(tp.position().add(0, -0.3, 0));
            if (pr == null || tp.ticks() <= 0) continue;
            double time = tp.ticks() * 50 / 1000.0;
            String text = String.format(Locale.ROOT, "%.1f", time) + " сек.";
            int tw = Render2D.textWidth(text);
            float s = 0.8f;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(pr[0], pr[1]);
            ctx.getMatrices().scale(s, s);
            int w = tw + 22;
            ctx.fill(-w / 2, -3, w / 2, 11, 0x50181818);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(-w / 2f + 2, -2);
            ctx.getMatrices().scale(0.75f, 0.75f);
            ctx.drawItem(tp.icon(), 0, 0);
            ctx.getMatrices().popMatrix();
            Render2D.text(ctx, text, -w / 2 + 16, 0, 0xFFFFFFFF);
            ctx.getMatrices().popMatrix();
        }
    }
}
