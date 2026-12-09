package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;

/** Список включённых модулей. Вид зависит от стиля; можно перетаскивать. */
public class ArrayListHud extends Module {
    private final Setting.Num bgAlpha = add(new Setting.Num("Background", 170, 0, 255, 5));

    public ArrayListHud() {
        super("ArrayList", "Список включённых функций", Category.HUD, true);
        visibleInList = false;
    }

    @Override
    public void onRender(DrawContext ctx) {
        Theme t = Theme.current();
        int sw = mc.getWindow().getScaledWidth();

        List<Module> list = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m.visibleInList && m.toggleAnim.get() > 0.01f) list.add(m);
        }
        list.sort(Comparator.comparingInt((Module m) -> -Render2D.textWidth(m.name)));
        if (list.isEmpty()) return;

        final int h = 13;
        int maxW = 0;
        float totalH = 0;
        for (Module m : list) {
            maxW = Math.max(maxW, Render2D.textWidth(m.name) + 12);
            float a = m.toggleAnim.get();
            totalH += (h + 4) * (1f - (1f - a) * (1f - a));
        }
        boolean tagLeft = t.listStyle == Theme.ListStyle.TAG_LEFT;
        int[] pos = HudLayout.place("arraylist", tagLeft ? 4 : sw - 4 - maxW, 4, maxW, (int) totalH + 1);
        // список зеркалится: у левого края он растёт вправо, у правого — влево
        boolean onLeft = pos[0] + maxW / 2 < sw / 2;

        float y = pos[1];
        int i = 0;
        for (Module m : list) {
            float a = m.toggleAnim.get();
            float e = 1f - (1f - a) * (1f - a);
            int tw = Render2D.textWidth(m.name);
            int bg = Render2D.alpha(t.hudBg, (int) (bgAlpha.get() * e));
            int accent = Render2D.mulAlpha(Theme.accent(i * 0.25f), e);
            int iy = (int) y;
            int w = tw + (t.listStyle == Theme.ListStyle.PILL ? 12 : t.listStyle == Theme.ListStyle.TAG_LEFT ? 14 : 10);
            int x = onLeft ? (int) (pos[0] - w + w * e) : (int) (pos[0] + maxW - w * e);

            switch (t.listStyle) {
                case BAR_RIGHT, LINE_LEFT -> {
                    Render2D.roundRect(ctx, x, iy, w, h, Math.max(1, t.radius / 2), bg);
                    if (onLeft) {
                        Render2D.roundRect(ctx, x, iy + 2, 2, h - 4, 1, accent);
                        Render2D.text(ctx, m.name, x + 5, iy + 2, accent);
                    } else {
                        Render2D.roundRect(ctx, x + w - 2, iy + 2, 2, h - 4, 1, accent);
                        Render2D.text(ctx, m.name, x + 4, iy + 2, accent);
                    }
                }
                case PILL -> {
                    Render2D.roundRect(ctx, x, iy, w, h, h / 2, bg);
                    Render2D.roundOutline(ctx, x, iy, w, h, h / 2, Render2D.mulAlpha(accent, 0.55f));
                    Render2D.text(ctx, m.name, x + 6, iy + 2, accent);
                }
                case TAG_LEFT -> {
                    Render2D.roundRect(ctx, x, iy, w, h + 2, 4, bg);
                    if (onLeft) {
                        Render2D.roundRect(ctx, x + 3, iy + 3, 2, h - 4, 1, accent);
                        Render2D.text(ctx, m.name, x + 9, iy + 3, Render2D.mulAlpha(Theme.TEXT, e));
                    } else {
                        Render2D.roundRect(ctx, x + w - 5, iy + 3, 2, h - 4, 1, accent);
                        Render2D.text(ctx, m.name, x + 5, iy + 3, Render2D.mulAlpha(Theme.TEXT, e));
                    }
                }
            }
            y += (h + (tagLeft ? 4 : 1)) * e;
            i++;
        }
    }
}
