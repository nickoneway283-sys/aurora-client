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

/** Компактная плашка слева сверху: [кот] Cat Visuals | ник | fps | ping. */
public class Watermark extends Module {
    private final Setting.Bool user = add(new Setting.Bool("Username", true));
    private final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    private final Setting.Bool ping = add(new Setting.Bool("Ping", true));

    public Watermark() {
        super("Watermark", "Client info pill in the top-left", Category.HUD, true);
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

        final int h = 16;
        String name = AuroraClient.NAME;

        int w = 6 + 14 + 5 + Render2D.textWidth(name) + 6;
        for (String p : parts) w += 11 + Render2D.textWidth(p);
        w += 2;

        int[] p = HudLayout.place("watermark", 6, 6, w, h);
        int x = p[0], y = p[1];
        Render2D.panel(ctx, x, y, w, h, false);
        Render2D.catIcon(ctx, x + 6, y + 1, Theme.accent(0f));

        int cx = x + 6 + 14 + 5;
        cx += Render2D.gradientText(ctx, name, cx, y + 4, 0.4f);
        for (int i = 0; i < parts.size(); i++) {
            cx += 5;
            ctx.fill(cx, y + 4, cx + 1, y + h - 4, Render2D.alpha(0xFFFFFFFF, 45)); // разделитель
            cx += 6;
            Render2D.text(ctx, parts.get(i), cx, y + 4, i == 0 ? Theme.TEXT : Theme.DIM);
            cx += Render2D.textWidth(parts.get(i));
        }
    }
}
