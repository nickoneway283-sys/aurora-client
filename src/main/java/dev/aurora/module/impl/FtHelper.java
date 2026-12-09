package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import dev.aurora.setting.Setting;

/**
 * FT Helper: когда вы используете предмет «Трапка», «Пласт» или «Дезориентация»,
 * показывает радиус зоны на земле и таймер её действия.
 * Радиусы и время — настраиваемые приблизительные значения, подберите под свой сервер.
 */
public class FtHelper extends Module {
    private static final String[] NAMES = {"Трапка", "Пласт", "Дезориентация"};
    private static final String[][] KEYS = {{"трап", "trap"}, {"пласт", "plast"}, {"дезориент", "disorient"}};

    private final Setting.Bool rings = add(new Setting.Bool("Radius rings", true));
    private final Setting.Bool list = add(new Setting.Bool("Timer list", true));
    private final Setting.Num[] radius = {
            add(new Setting.Num("Trap radius", 5, 1, 20, 0.5)),
            add(new Setting.Num("Plast radius", 4, 1, 20, 0.5)),
            add(new Setting.Num("Disorient radius", 10, 1, 30, 0.5))};
    private final Setting.Num[] seconds = {
            add(new Setting.Num("Trap time (s)", 15, 1, 120, 1)),
            add(new Setting.Num("Plast time (s)", 20, 1, 120, 1)),
            add(new Setting.Num("Disorient time (s)", 10, 1, 120, 1))};

    private static final class Zone {
        final int type;
        final Vec3d pos;
        final long end;
        final double radius;
        final double total;

        Zone(int type, Vec3d pos, long end, double radius, double total) {
            this.type = type;
            this.pos = pos;
            this.end = end;
            this.radius = radius;
            this.total = total;
        }
    }

    private final List<Zone> zones = new ArrayList<>();
    private long lastStart;

    public FtHelper() {
        super("FT Helper", "Radius and timers for trap / plast / disorientation", Category.INFO, false);
    }

    /** Вызывается из событий использования предмета/блока (клиентская сторона). */
    public static void onUse(ItemStack stack, Vec3d at) {
        FtHelper m = ModuleManager.get(FtHelper.class);
        if (m == null || !m.isEnabled() || stack.isEmpty()) return;
        m.handle(stack.getName().getString().toLowerCase(Locale.ROOT), at);
    }

    private void handle(String itemName, Vec3d at) {
        long now = System.currentTimeMillis();
        if (now - lastStart < 400) return; // блок + предмет могут сработать подряд
        for (int i = 0; i < KEYS.length; i++) {
            for (String k : KEYS[i]) {
                if (itemName.contains(k)) {
                    double secs = seconds[i].get();
                    zones.add(new Zone(i, at, now + (long) (secs * 1000), radius[i].get(), secs));
                    lastStart = now;
                    return;
                }
            }
        }
    }

    @Override
    public void onTick() {
        long now = System.currentTimeMillis();
        zones.removeIf(z -> z.end < now);
    }

    @Override
    public void onDisable() {
        zones.clear();
    }

    @Override
    public void onRender(DrawContext ctx) {
        long now = System.currentTimeMillis();
        if (rings.get() && !zones.isEmpty() && Projection.begin(mc.getRenderTickCounter().getTickProgress(false))) {
            for (Zone z : zones) {
                int col = Theme.accent(z.type * 1.3f);
                Predictions.ring(ctx, z.pos, z.radius, col);
                float[] c = Projection.project(z.pos.add(0, 1.0, 0));
                if (c != null) {
                    String t = NAMES[z.type] + " " + String.format(Locale.ROOT, "%.1f", (z.end - now) / 1000.0);
                    Render2D.textCentered(ctx, t, (int) c[0], (int) c[1], Theme.TEXT);
                }
            }
        }

        if (!list.get()) return;
        boolean edit = HudLayout.editing();
        if (zones.isEmpty() && !edit) return;
        int rows = Math.max(1, zones.size());
        int w = 130, rowH = 14, h = rows * rowH + 6;
        int[] p = HudLayout.place("fthelper", mc.getWindow().getScaledWidth() - w - 6,
                mc.getWindow().getScaledHeight() / 2 - 20, w, h);
        Render2D.panel(ctx, p[0], p[1], w, h, false);
        if (zones.isEmpty()) {
            Render2D.text(ctx, "FT Helper", p[0] + 8, p[1] + 7, Theme.DIM);
            return;
        }
        int y = p[1] + 4;
        for (Zone z : zones) {
            double left = Math.max(0, (z.end - now) / 1000.0);
            Render2D.text(ctx, NAMES[z.type], p[0] + 8, y + 1, Theme.TEXT);
            String t = String.format(Locale.ROOT, "%.1fs", left);
            Render2D.text(ctx, t, p[0] + w - 8 - Render2D.textWidth(t), y + 1, Theme.accent(z.type * 1.3f));
            int bw = (int) ((w - 16) * Math.min(1.0, left / z.total));
            ctx.fill(p[0] + 8, y + 11, p[0] + 8 + bw, y + 12, Theme.accent(z.type * 1.3f));
            y += rowH;
        }
    }
}
