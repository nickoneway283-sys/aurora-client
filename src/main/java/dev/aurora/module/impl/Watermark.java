package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.AuroraClient;
import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Компактная плашка слева сверху: [кот] Open Visual | ник | fps | ping. */
public class Watermark extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Style", 0, "1", "2", "3", "4"));
    private final Setting.Bool user = add(new Setting.Bool("Username", true));
    private final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    private final Setting.Bool ping = add(new Setting.Bool("Ping", true));
    private final Setting.Bool clock = add(new Setting.Bool("Clock", true));

    public Watermark() {
        super("Watermark", "Плашка с названием клиента, ником, FPS и пингом (4 стиля)", Category.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx) {
        List<String> parts = new ArrayList<>();
        if (user.get()) parts.add(mc.getSession().getUsername());
        if (fps.get()) parts.add(mc.getCurrentFps() + " fps");
        if (ping.get() && mc.getNetworkHandler() != null && mc.player != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            parts.add((e == null ? 0 : e.getLatency()) + " ms");
        }

        if (clock.get()) {
            java.time.LocalTime now = java.time.LocalTime.now();
            parts.add(String.format("%02d:%02d", now.getHour(), now.getMinute()));
        }
        final int h = 16;
        String name = AuroraClient.NAME;

        int st = style.index();
        String shown = st == 2 ? "o p e n" : st == 3 ? "OV" : name;
        int iconW = st < 2 ? 14 + 5 : 0;
        int w = 6 + iconW + Render2D.textWidth(shown) + (st == 2 ? 6 + Render2D.textWidth("visuals") : 0) + 6;
        for (String p : parts) w += 11 + Render2D.textWidth(p);
        w += 2;

        int[] p = HudLayout.place("watermark", (mc.getWindow().getScaledWidth() - w) / 2, 6, w, h);
        int x = p[0], y = p[1];
        Render2D.panel(ctx, x, y, w, h, false);
        int cx = x + 6;
        if (st == 0) dev.aurora.render.Logo.draw(ctx, x + 5, y + 1, 14);
        else if (st == 1) {
            Render2D.roundRect(ctx, x + 4, y + 1, 16, 14, 5, Render2D.alpha(Theme.accent(0.3f), 90));
            dev.aurora.render.Logo.draw(ctx, x + 5, y + 1, 14);
        }
        cx += iconW;
        if (st == 3) {   // плашка-тег «CAT»
            int tw = Render2D.textWidth(shown) + 8;
            Render2D.roundRectGradient(ctx, cx - 3, y + 2, tw, h - 4, 4, Theme.accent(0f), Theme.accent(0.5f), true);
            Render2D.text(ctx, shown, cx + 1, y + 4, 0xFF14101C);
            cx += tw - 3;
        } else {
            cx += Render2D.gradientText(ctx, shown, cx, y + 4, 0.4f);
            if (st == 2) {
                cx += 6;
                Render2D.text(ctx, "visuals", cx, y + 4, Theme.DIM);
                cx += Render2D.textWidth("visuals");
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            cx += 5;
            ctx.fill(cx, y + 4, cx + 1, y + h - 4, Render2D.alpha(0xFFFFFFFF, 45)); // разделитель
            cx += 6;
            Render2D.text(ctx, parts.get(i), cx, y + 4, i == 0 ? Theme.TEXT : Theme.DIM);
            cx += Render2D.textWidth(parts.get(i));
        }
    }
}
