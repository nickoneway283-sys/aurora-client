package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Draw;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Косметика: нимб, корона, рожки, кошачьи уши, крылья, орбита. Рисуется проекцией на экран. */
public class Cosmetics extends Module {
    private final Setting.Mode type = add(new Setting.Mode("Type", 0, "Halo", "Crown", "Horns", "Cat ears", "Wings", "Orbit"));
    private final Setting.Bool others = add(new Setting.Bool("Other players", false));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFFE27A));

    public Cosmetics() {
        super("Cosmetics", "Косметика: нимб, корона, рожки, уши, крылья", Category.VISUALS, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.world == null || mc.player == null) return;
        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;
        if (Projection.thirdPerson()) draw(ctx, mc.player, td);
        if (others.get()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p != mc.player && p.squaredDistanceTo(mc.player) < 40 * 40) draw(ctx, p, td);
            }
        }
    }

    private void line(DrawContext ctx, Vec3d a, Vec3d b, int col) {
        Overlay.line3(ctx, a, b, col);
    }

    private void draw(DrawContext ctx, PlayerEntity e, float td) {
        Vec3d base = e.getLerpedPos(td);
        double h = e.getHeight();
        double yaw = Math.toRadians(e.getYaw(td));
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d side = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3d head = base.add(0, h, 0);
        double t = System.currentTimeMillis() / 1000.0;
        int col = Colors.of(theme, color, 0f);
        int soft = Render2D.mulAlpha(col, 0.6f);

        switch (type.index()) {
            case 0 -> {
                Vec3d c = head.add(0, 0.22 + 0.03 * Math.sin(t * 2), 0);
                Overlay.ring(ctx, c, 0.28, col, 28);
                Overlay.ring(ctx, c, 0.24, soft, 28);
            }
            case 1 -> {
                Vec3d c = head.add(0, 0.05, 0);
                Overlay.ring(ctx, c, 0.3, col, 24);
                Overlay.ring(ctx, c.add(0, 0.12, 0), 0.3, soft, 24);
                for (int k = 0; k < 5; k++) {
                    double a = k * Math.PI * 2 / 5;
                    Vec3d lo = c.add(Math.cos(a) * 0.3, 0, Math.sin(a) * 0.3);
                    Vec3d hi = c.add(Math.cos(a) * 0.3, 0.26, Math.sin(a) * 0.3);
                    line(ctx, lo, hi, col);
                    Vec3d nx = c.add(Math.cos(a + Math.PI / 5 * 2) * 0.3, 0.12, Math.sin(a + Math.PI / 5 * 2) * 0.3);
                    line(ctx, hi, nx, soft);
                }
            }
            case 2 -> {
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    Vec3d b = head.add(side.multiply(0.18 * sgn)).add(fwd.multiply(0.05));
                    Vec3d m = b.add(side.multiply(0.1 * sgn)).add(0, 0.18, 0);
                    Vec3d tip = m.add(side.multiply(-0.04 * sgn)).add(0, 0.14, 0);
                    line(ctx, b, m, col);
                    line(ctx, m, tip, col);
                }
            }
            case 3 -> {
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    Vec3d b1 = head.add(side.multiply(0.28 * sgn));
                    Vec3d b2 = head.add(side.multiply(0.08 * sgn));
                    Vec3d tip = head.add(side.multiply(0.2 * sgn)).add(0, 0.25, 0);
                    line(ctx, b1, tip, col);
                    line(ctx, b2, tip, col);
                    line(ctx, b1, b2, soft);
                }
            }
            case 4 -> {
                Vec3d root = base.add(0, h * 0.72, 0).subtract(fwd.multiply(0.2));
                double flap = Math.sin(t * 3) * 0.12;
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    Vec3d prev = null;
                    for (int k = 0; k < 4; k++) {
                        Vec3d tip = root.add(side.multiply((0.5 + 0.28 * k) * sgn)).subtract(fwd.multiply(0.15 + flap)).add(0, 0.55 - k * 0.22, 0);
                        line(ctx, root, tip, k % 2 == 0 ? col : soft);
                        if (prev != null) line(ctx, prev, tip, soft);
                        prev = tip;
                    }
                }
            }
            default -> {
                for (int k = 0; k < 3; k++) {
                    double a = t * 1.8 + k * Math.PI * 2 / 3;
                    Vec3d pos = head.add(Math.cos(a) * 0.55, 0.3 + 0.08 * Math.sin(t * 3 + k), Math.sin(a) * 0.55);
                    float[] s = Projection.project(pos);
                    if (s == null) continue;
                    int r = Math.max(2, (int) (0.06 * Projection.unit(pos)));
                    Overlay.diamond(ctx, s[0], s[1], r + 2, Render2D.mulAlpha(col, 0.25f));
                    Overlay.diamond(ctx, s[0], s[1], r, col);
                }
            }
        }
    }
}
