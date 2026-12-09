package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.AuroraClient;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Плашка в левом верхнем углу: название клиента | ник | FPS | пинг. */
public class Watermark extends Module {
    private final Setting.Bool user = add(new Setting.Bool("Username", true));
    private final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    private final Setting.Bool ping = add(new Setting.Bool("Ping", true));

    public Watermark() {
        super("Watermark", "Client info panel in the top-left", Category.HUD, true);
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

        String name = AuroraClient.NAME;
        String sep = " | ";
        int w = 12 + Render2D.textWidth(name);
        for (String p : parts) w += Render2D.textWidth(sep) + Render2D.textWidth(p);

        int x = 6, y = 6, h = 16;
        Render2D.panel(ctx, x, y, w, h, true);

        int cx = x + 6;
        cx += Render2D.gradientText(ctx, name, cx, y + 4, 0f);
        for (String p : parts) {
            Render2D.text(ctx, sep, cx, y + 4, Theme.DIM_DARK);
            cx += Render2D.textWidth(sep);
            Render2D.text(ctx, p, cx, y + 4, Theme.TEXT);
            cx += Render2D.textWidth(p);
        }
    }
}
