package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/** Расходящееся кольцо на земле при прыжке (и по желанию при приземлении). */
public class JumpCircle extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Ring", "Double", "Disc", "Wave"));
    private final Setting.Num radius = add(new Setting.Num("Radius", 2.0, 0.5, 5.0, 0.1));
    private final Setting.Num time = add(new Setting.Num("Duration (s)", 0.7, 0.2, 2.0, 0.1));
    private final Setting.Bool land = add(new Setting.Bool("On landing", false));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFF7AD7FF));

    private static final class Circle {
        final Vec3d pos;
        final long t0 = System.currentTimeMillis();

        Circle(Vec3d pos) {
            this.pos = pos;
        }
    }

    private final List<Circle> circles = new ArrayList<>();
    private boolean wasGround = true;

    public JumpCircle() {
        super("JumpCircle", "Кольцо на земле при прыжке", Category.WORLD, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        boolean g = mc.player.isOnGround();
        Vec3d feet = new Vec3d(mc.player.getX(), mc.player.getY() + 0.03, mc.player.getZ());
        if (wasGround && !g && mc.player.getVelocity().y > 0.1) circles.add(new Circle(feet));
        if (!wasGround && g && land.get()) circles.add(new Circle(feet));
        wasGround = g;
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (circles.isEmpty()) return;
        long now = System.currentTimeMillis();
        long dur = (long) (time.get() * 1000);
        circles.removeIf(c -> now - c.t0 > dur);
        if (circles.isEmpty() || !Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;

        for (Circle c : circles) {
            float t = (now - c.t0) / (float) dur;
            float ease = 1f - (1f - t) * (1f - t);
            double r = 0.2 + radius.get() * ease;
            float alpha = 1f - t;
            int col = Render2D.mulAlpha(Colors.of(theme, color, t * 2f), alpha);
            Overlay.ring(ctx, c.pos, r * 1.05, Render2D.mulAlpha(col, 0.3f), 36);   // мягкое свечение
            Overlay.ring(ctx, c.pos, r * 0.95, Render2D.mulAlpha(col, 0.3f), 36);
            switch (style.index()) {
                case 3 -> {
                    for (int k = 0; k < 3; k++) {
                        float tk = Math.max(0f, t - k * 0.18f);
                        double rk = 0.2 + radius.get() * (1f - (1f - tk) * (1f - tk));
                        Overlay.ring(ctx, c.pos, rk, Render2D.mulAlpha(col, 1f - k * 0.25f), 36);
                    }
                }
                case 0 -> Overlay.ring(ctx, c.pos, r, col, 36);
                case 1 -> {
                    Overlay.ring(ctx, c.pos, r, col, 36);
                    Overlay.ring(ctx, c.pos, r * 0.7, Render2D.mulAlpha(col, 0.7f), 32);
                }
                default -> {
                    for (int k = 1; k <= 5; k++) Overlay.ring(ctx, c.pos, r * k / 5.0, Render2D.mulAlpha(col, 0.35f + 0.1f * k), 28);
                }
            }
        }
    }
}
