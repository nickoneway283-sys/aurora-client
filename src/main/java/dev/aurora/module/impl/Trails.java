package dev.aurora.module.impl;

import java.util.ArrayDeque;
import java.util.Iterator;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Draw;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/** След за игроком: линия, лента или точки. */
public class Trails extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Line", "Ribbon", "Dots"));
    private final Setting.Num length = add(new Setting.Num("Length (s)", 1.5, 0.3, 4.0, 0.1));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", true));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFF9AD5));

    private record Pt(Vec3d pos, long t) {}

    private final ArrayDeque<Pt> pts = new ArrayDeque<>();

    public Trails() {
        super("Trails", "Светящийся след за игроком", Category.VISUALS, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onDisable() {
        pts.clear();
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        pts.addLast(new Pt(new Vec3d(mc.player.getX(), mc.player.getY() + 0.1, mc.player.getZ()), System.currentTimeMillis()));
        long lim = (long) (length.get() * 1000);
        long now = System.currentTimeMillis();
        while (!pts.isEmpty() && now - pts.peekFirst().t() > lim) pts.pollFirst();
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (pts.size() < 2 || !Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) return;
        long now = System.currentTimeMillis();
        long lim = (long) (length.get() * 1000);
        float[] prev = null, prevTop = null;
        int i = 0;
        for (Iterator<Pt> it = pts.iterator(); it.hasNext(); i++) {
            Pt p = it.next();
            float a = 1f - (now - p.t()) / (float) lim;
            if (a <= 0) { prev = null; prevTop = null; continue; }
            int col = Render2D.mulAlpha(Colors.of(theme, color, i * 0.01f), a);
            float[] s = Projection.project(p.pos());
            float[] top = style.index() == 1 ? Projection.project(p.pos().add(0, 0.9, 0)) : null;
            if (s != null) {
                switch (style.index()) {
                    case 2 -> { if (i % 2 == 0) Draw.dot(ctx, s[0], s[1], 2, col); }
                    default -> {
                        if (prev != null) Draw.line(ctx, prev[0], prev[1], s[0], s[1], col, false);
                        if (top != null) {
                            if (prevTop != null) Draw.line(ctx, prevTop[0], prevTop[1], top[0], top[1], col, false);
                            if (i % 3 == 0) Draw.line(ctx, s[0], s[1], top[0], top[1], Render2D.mulAlpha(col, 0.4f), false);
                        }
                    }
                }
            }
            prev = s;
            prevTop = top;
        }
    }
}
