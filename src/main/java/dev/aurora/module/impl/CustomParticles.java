package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.Targeting;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Собственные частицы: звёзды, сердца, квадраты, снег. Появляются при ударе и/или вокруг игрока. */
public class CustomParticles extends Module {
    private final Setting.Mode shape = add(new Setting.Mode("Shape", 0, "Stars", "Hearts", "Squares", "Snow"));
    private final Setting.Bool onHit = add(new Setting.Bool("On hit", true));
    private final Setting.Bool ambient = add(new Setting.Bool("Around me", false));
    private final Setting.Num amount = add(new Setting.Num("Amount", 12, 3, 40, 1));
    private final Setting.Num life = add(new Setting.Num("Lifetime (s)", 1.2, 0.4, 3.0, 0.1));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFFD1F0));

    private static final class P {
        Vec3d pos, vel;
        int age, max;
        float phase;
    }

    private final List<P> list = new ArrayList<>();
    private final Random rnd = new Random();

    public CustomParticles() {
        super("CustomParticles", "Свои частицы при ударе и вокруг игрока", Category.WORLD, false);
        color.visible = () -> !theme.get();
    }

    private void spawn(Vec3d c, double spread, int n, boolean up) {
        for (int i = 0; i < n && list.size() < 400; i++) {
            P p = new P();
            p.pos = c.add((rnd.nextDouble() - 0.5) * spread, (rnd.nextDouble() - 0.5) * spread, (rnd.nextDouble() - 0.5) * spread);
            double sp = up ? 0.01 : 0.06;
            p.vel = new Vec3d((rnd.nextDouble() - 0.5) * sp * 2, up ? 0.02 + rnd.nextDouble() * 0.02 : (rnd.nextDouble() - 0.2) * sp * 2,
                    (rnd.nextDouble() - 0.5) * sp * 2);
            p.max = (int) (life.get() * 20 * (0.7 + rnd.nextDouble() * 0.6));
            p.phase = rnd.nextFloat();
            list.add(p);
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        if (onHit.get() && Targeting.justHit()) {
            LivingEntity t = Targeting.get();
            if (t != null) spawn(new Vec3d(t.getX(), t.getY() + t.getHeight() * 0.6, t.getZ()), 0.8, (int) amount.get(), false);
        }
        if (ambient.get() && mc.player.age % 3 == 0) {
            spawn(new Vec3d(mc.player.getX(), mc.player.getY() + 1, mc.player.getZ()), 4.0, 1, shape.index() == 3);
        }
        boolean snow = shape.index() == 3;
        for (P p : list) {
            p.age++;
            p.pos = p.pos.add(p.vel);
            p.vel = new Vec3d(p.vel.x * 0.96, snow ? -0.01 : p.vel.y * 0.96 - 0.002, p.vel.z * 0.96);
        }
        list.removeIf(p -> p.age >= p.max);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (list.isEmpty() || !Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;
        for (P p : list) {
            float[] s = Projection.project(p.pos);
            if (s == null) continue;
            float a = 1f - (float) p.age / p.max;
            int col = Render2D.mulAlpha(Colors.of(theme, color, p.phase), Math.min(1f, a * 1.5f));
            int cell = Math.max(1, Math.min(3, Math.round(Projection.unit(p.pos) * 0.04f)));
            switch (shape.index()) {
                case 0 -> Overlay.sprite(ctx, Overlay.STAR, s[0], s[1], cell, col, col);
                case 1 -> Overlay.sprite(ctx, Overlay.HEART, s[0], s[1], cell, col, col);
                case 2 -> Overlay.diamond(ctx, s[0], s[1], cell + 1, col);
                default -> ctx.fill((int) s[0], (int) s[1], (int) s[0] + cell + 1, (int) s[1] + cell + 1, col);
            }
        }
    }
}
