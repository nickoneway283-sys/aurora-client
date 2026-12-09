package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Draw;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Траектория броска трезубца, жемчуга Эндера и зелий (взрывных/затяжных).
 * Рисуется поверх экрана (проекция), без хуков рендера мира.
 */
public class Predictions extends Module {
    private final Setting.Bool trident = add(new Setting.Bool("Trident", true));
    private final Setting.Bool pearl = add(new Setting.Bool("Ender pearl", true));
    private final Setting.Bool potions = add(new Setting.Bool("Potions", true));
    private final Setting.Bool other = add(new Setting.Bool("Snowball / egg", false));
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2"));

    public Predictions() {
        super("Predictions", "Траектория трезубца, жемчуга и зелий", Category.VISUALS, false);
    }

    @Override
    public void onRender(net.minecraft.client.gui.DrawContext ctx) {
        if (mc.player == null || mc.world == null) return;
        ItemStack stack = pick(mc.player.getMainHandStack());
        if (stack == null) stack = pick(mc.player.getOffHandStack());
        if (stack == null) return;

        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;

        double speed, grav = 0.03, pitchOff = 0;
        boolean potion = false;
        if (stack.isOf(Items.TRIDENT)) { speed = 2.5; grav = 0.05; }
        else if (stack.isOf(Items.SPLASH_POTION) || stack.isOf(Items.LINGERING_POTION)) {
            speed = 0.5; grav = 0.05; pitchOff = -20; potion = true;
        } else speed = 1.5; // жемчуг, снежок, яйцо

        Vec3d base = mc.player.getLerpedPos(td);
        Vec3d pos = base.add(0, mc.player.getEyeHeight(mc.player.getPose()) - 0.1, 0);
        Vec3d vel = Projection.dir(mc.player.getYaw(td), (float) (mc.player.getPitch(td) + pitchOff)).multiply(speed);
        Vec3d pv = mc.player.getVelocity();
        vel = vel.add(pv.x, mc.player.isOnGround() ? 0 : pv.y, pv.z);

        List<Vec3d> pts = new ArrayList<>();
        pts.add(pos);
        boolean hit = false;
        for (int i = 0; i < 120; i++) {
            Vec3d next = pos.add(vel);
            BlockHitResult r = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, mc.player));
            if (r.getType() != HitResult.Type.MISS) {
                next = r.getPos();
                hit = true;
            }
            pts.add(next);
            if (hit || next.y < -64) break;
            vel = vel.multiply(0.99).add(0, -grav, 0);
            pos = next;
        }

        boolean dotted = style.index() == 1;
        float[] prev = null;
        for (int i = 0; i < pts.size(); i++) {
            float[] cur = Projection.project(pts.get(i));
            if (cur != null && prev != null) {
                Draw.line(ctx, prev[0], prev[1], cur[0], cur[1], Theme.accent(i * 0.08f), dotted);
            }
            prev = cur;
        }

        Vec3d end = pts.get(pts.size() - 1);
        float[] e = Projection.project(end);
        if (e == null) return;
        int col = hit ? Theme.GREEN : Theme.DIM;
        Draw.dot(ctx, e[0], e[1], 2, col);
        if (potion && hit) ring(ctx, end, 4.0, col);
        String dist = String.format(Locale.ROOT, "%.1f m", end.distanceTo(base));
        Render2D.text(ctx, dist, (int) e[0] + 6, (int) e[1] - 4, Theme.TEXT);
    }

    private ItemStack pick(ItemStack s) {
        if (s.isEmpty()) return null;
        if (trident.get() && s.isOf(Items.TRIDENT)) return s;
        if (pearl.get() && s.isOf(Items.ENDER_PEARL)) return s;
        if (potions.get() && (s.isOf(Items.SPLASH_POTION) || s.isOf(Items.LINGERING_POTION))) return s;
        if (other.get() && (s.isOf(Items.SNOWBALL) || s.isOf(Items.EGG))) return s;
        return null;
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
}
