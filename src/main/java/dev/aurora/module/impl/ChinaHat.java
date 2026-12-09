package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Draw;
import dev.aurora.render.Projection;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Визуальная «китайская шляпа» над головой. Рисуется проекцией на экран; 4 стиля. */
public class ChinaHat extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2", "3", "4"));
    private final Setting.Num size = add(new Setting.Num("Size", 0.55, 0.25, 1.0, 0.05));
    private final Setting.Num height = add(new Setting.Num("Height", 0.4, 0.1, 0.9, 0.05));
    private final Setting.Bool spin = add(new Setting.Bool("Rotate", true));
    private final Setting.Bool others = add(new Setting.Bool("On other players", true));

    public ChinaHat() {
        super("ChinaHat", "Cosmetic hat above the head", Category.VISUALS, false);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null || mc.world == null) return;
        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;

        if (Projection.thirdPerson()) hat(ctx, mc.player, td);
        if (others.get()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player || p.isInvisible() || p.distanceTo(mc.player) > 48 || !mc.player.canSee(p)) continue;
                hat(ctx, p, td);
            }
        }
    }

    private void hat(DrawContext ctx, PlayerEntity p, float td) {
        Vec3d base = p.getLerpedPos(td).add(0, p.getHeight() + 0.02, 0);
        double r = size.get(), h = height.get();
        double rot = spin.get() ? System.currentTimeMillis() / 1200.0 : 0;
        Vec3d apex = base.add(0, h, 0);
        int st = style.index();

        switch (st) {
            case 0 -> { // конус: кольцо + спицы
                ring(ctx, base, r, rot, 0f);
                for (int i = 0; i < 12; i++) spoke(ctx, base, apex, r, rot, i, 12);
            }
            case 1 -> { // кольца, уменьшающиеся к вершине
                for (int i = 0; i < 4; i++) {
                    double k = 1.0 - i / 4.0;
                    ring(ctx, base.add(0, h * (1 - k), 0), r * k, rot, i * 0.5f);
                }
            }
            case 2 -> { // плотная «заливка»
                ring(ctx, base, r, rot, 0f);
                ring(ctx, base.add(0, h * 0.35, 0), r * 0.65, rot, 0.6f);
                ring(ctx, base.add(0, h * 0.7, 0), r * 0.3, rot, 1.2f);
                for (int i = 0; i < 28; i++) spoke(ctx, base, apex, r, rot, i, 28);
            }
            default -> { // нимб
                Vec3d halo = base.add(0, 0.12, 0);
                ring(ctx, halo, r * 0.8, rot, 0f);
                ring(ctx, halo.add(0, 0.04, 0), r * 0.8, rot, 0.8f);
            }
        }
    }

    private void ring(DrawContext ctx, Vec3d c, double r, double rot, float phase) {
        float[] prev = null;
        for (int i = 0; i <= 32; i++) {
            double a = Math.PI * 2 * i / 32 + rot;
            float[] s = Projection.project(c.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (s != null && prev != null) Draw.line(ctx, prev[0], prev[1], s[0], s[1], Theme.accent(phase + i * 0.2f), false);
            prev = s;
        }
    }

    private void spoke(DrawContext ctx, Vec3d base, Vec3d apex, double r, double rot, int i, int n) {
        double a = Math.PI * 2 * i / n + rot;
        float[] s = Projection.project(base.add(Math.cos(a) * r, 0, Math.sin(a) * r));
        float[] t = Projection.project(apex);
        if (s != null && t != null) Draw.line(ctx, s[0], s[1], t[0], t[1], Theme.accent(i * 0.3f), false);
    }
}
