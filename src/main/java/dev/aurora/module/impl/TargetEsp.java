package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.Targeting;
import dev.aurora.render.Animation;
import dev.aurora.render.Colors;
import dev.aurora.render.Draw;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Эффект вокруг цели: череп, кристаллы, кольцо или маркер над головой. Рисуется проекцией на экран. */
public class TargetEsp extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Skull", "Crystals", "Ring", "Marker", "Helix", "Atoms"));
    private final Setting.Num size = add(new Setting.Num("Size", 1.0, 0.5, 2.0, 0.1));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFC9A8FF));

    private final Animation fade = new Animation(0, 10);
    private LivingEntity last;

    public TargetEsp() {
        super("TargetEsp", "Эффект вокруг цели: череп, кристаллы, кольцо, маркер", Category.WORLD, true);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onRender(DrawContext ctx) {
        LivingEntity t = Targeting.get();
        if (t != null) last = t;
        fade.setTarget(t != null ? 1f : 0f);
        float a = fade.get();
        if (a < 0.02f || last == null || last.isRemoved()) return;

        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;

        Vec3d base = last.getLerpedPos(td);
        double hgt = last.getHeight();
        Vec3d center = base.add(0, hgt * 0.5, 0);
        int col = Colors.of(theme, color, 0f);
        double time = System.currentTimeMillis() / 1000.0;
        double sz = size.get();

        switch (style.index()) {
            case 0 -> { // череп по центру цели
                float[] p = Projection.project(center);
                if (p == null) return;
                int cell = Math.max(1, Math.min(12, Math.round((float) (0.9 * Projection.unit(center) * sz / 11))));
                Overlay.sprite(ctx, Overlay.SKULL, p[0], p[1], cell,
                        Render2D.mulAlpha(0xFFE9F0FF, a * 0.8f), Render2D.mulAlpha(0xFF14161E, a * 0.95f));
            }
            case 1 -> { // кристаллы по орбитам
                for (int k = 0; k < 7; k++) {
                    double ang = time * 1.6 + k * Math.PI * 2 / 7;
                    double r = (0.7 + 0.12 * Math.sin(time * 2 + k)) * sz;
                    double y = hgt * (0.1 + 0.8 * k / 6.0) + 0.15 * Math.sin(time * 3 + k);
                    Vec3d pos = base.add(Math.cos(ang) * r, y, Math.sin(ang) * r);
                    float[] p = Projection.project(pos);
                    if (p == null) continue;
                    int rad = Math.max(2, (int) (0.1 * Projection.unit(pos) * sz));
                    Overlay.diamond(ctx, p[0], p[1], rad + 2, Render2D.mulAlpha(col, a * 0.25f));
                    Overlay.diamond(ctx, p[0], p[1], rad, Render2D.mulAlpha(col, a * 0.85f));
                    Overlay.diamond(ctx, p[0] - 1, p[1] - 1, Math.max(1, rad / 3), Render2D.mulAlpha(0xFFFFFFFF, a * 0.9f));
                }
            }
            case 2 -> { // кольца, бегущие вдоль тела
                for (int k = 0; k < 2; k++) {
                    double h = hgt * (0.5 + 0.5 * Math.sin(time * 2 + k * Math.PI));
                    Overlay.ring(ctx, base.add(0, h, 0), 0.55 * sz, Render2D.mulAlpha(col, a * 0.9f), 32);
                }
                Overlay.ring(ctx, base.add(0, 0.05, 0), 0.7 * sz, Render2D.mulAlpha(col, a * 0.5f), 32);
            }
            case 4 -> helix(ctx, base, hgt, a, sz, time);
            case 5 -> atoms(ctx, center, a, sz, time, col);
            default -> { // вращающийся маркер над головой
                Vec3d top = base.add(0, hgt + 0.55 * sz, 0);
                float[] p = Projection.project(top);
                if (p == null) return;
                int rad = Math.max(3, (int) (0.16 * Projection.unit(top) * sz));
                Overlay.diamond(ctx, p[0], p[1], rad, Render2D.mulAlpha(col, a * 0.9f));
                Overlay.diamond(ctx, p[0], p[1], Math.max(1, rad / 2), Render2D.mulAlpha(0xFFFFFFFF, a * 0.9f));
                for (int k = 0; k < 4; k++) {
                    double ang = time * 2 + k * Math.PI / 2;
                    float dx = (float) Math.cos(ang) * (rad + 7), dy = (float) Math.sin(ang) * (rad + 7);
                    Draw.line(ctx, p[0] + dx * 0.6f, p[1] + dy * 0.6f, p[0] + dx, p[1] + dy,
                            Render2D.mulAlpha(col, a * 0.8f), false);
                }
            }
        }
    }

    /** Helix: три спирали светящихся частиц со шлейфом (по мотивам Wissend). */
    private void helix(DrawContext ctx, Vec3d base, double hgt, float a, double sz, double time) {
        final int trail = 30;
        double[] fixedY = {1.65, 1.05, 0.45};
        double t = time * 1000.0 / (700.0 / 4.0);
        double tv = time * 1000.0 / (950.0 / 4.0);
        for (int k = 0; k < 3; k++) {
            double kSin = Math.sin(Math.toRadians(5 + k));
            for (int j = trail - 1; j >= 0; j--) {
                float kf = j / (float) trail;
                double tj = t - j * 0.05, tvj = tv + j * 0.2;
                double cyc = (Math.sin(tvj) + 1.0) * 0.6 + kSin + Math.sin(-j * 0.06) * 0.3;
                double ang = Math.toRadians(k * 120.0) + Math.toRadians(tj * 50.0 % 360.0);
                double r = 0.6 * sz;
                double y = (fixedY[k] + (cyc - 0.5) * 0.4) * (hgt / 1.8);
                Vec3d pos = base.add(Math.cos(ang) * r, y, Math.sin(ang) * r);
                float[] s = Projection.project(pos);
                if (s == null) continue;
                int rad = Math.max(1, Math.round((float) (0.16 * Projection.unit(pos) * sz * (1f - kf * 0.7f))));
                int c = Colors.of(theme, color, k * 0.3f + kf * 0.4f);
                float al = a * (1f - kf * 0.85f);
                Draw.dot(ctx, s[0], s[1], rad + 2, Render2D.mulAlpha(c, al * 0.18f));
                Draw.dot(ctx, s[0], s[1], rad, Render2D.mulAlpha(c, al * 0.85f));
            }
        }
    }

    /** Atoms: три наклонённых вращающихся кольца с бегущими шариками. */
    private void atoms(DrawContext ctx, Vec3d center, float a, double sz, double time, int col) {
        double R = 0.7 * sz;
        int segs = 48;
        int c2 = theme.get() ? Theme.accent(0.5f) : col;
        for (int ring = 0; ring < 3; ring++) {
            double ry = Math.toRadians(time * 60 + ring * 120), rx = Math.toRadians(ring * 60);
            float[] prev = null;
            for (int i = 0; i <= segs; i++) {
                double ang = Math.PI * 2 * i / segs;
                float[] s = Projection.project(center.add(ringPoint(ang, R, rx, ry)));
                if (s != null && prev != null) {
                    Draw.line(ctx, prev[0], prev[1], s[0], s[1], Render2D.mulAlpha(Render2D.lerp(col, c2, i / (float) segs), a * 0.8f), false);
                }
                prev = s;
            }
            for (int p = 0; p < 6; p++) {
                double ang = Math.PI * 2 * p / 6 + time * 2;
                Vec3d pos = center.add(ringPoint(ang, R, rx, ry));
                float[] s = Projection.project(pos);
                if (s == null) continue;
                int c = Render2D.lerp(col, c2, p / 6f);
                int rad = Math.max(1, (int) (0.05 * Projection.unit(pos)));
                Draw.dot(ctx, s[0], s[1], rad + 2, Render2D.mulAlpha(c, a * 0.25f));
                Draw.dot(ctx, s[0], s[1], rad, Render2D.mulAlpha(c, a));
            }
        }
    }

    private static Vec3d ringPoint(double ang, double r, double rx, double ry) {
        double x = Math.cos(ang) * r, z = Math.sin(ang) * r;
        double x1 = x * Math.cos(ry) + z * Math.sin(ry);
        double z1 = -x * Math.sin(ry) + z * Math.cos(ry);
        double y2 = -z1 * Math.sin(rx);
        double z2 = z1 * Math.cos(rx);
        return new Vec3d(x1, y2, z2);
    }
}
