package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** FPS / пинг / скорость (блоков в секунду) в правом нижнем углу. */
public class Info extends Module {
    private final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    private final Setting.Bool ping = add(new Setting.Bool("Ping", true));
    private final Setting.Bool bps = add(new Setting.Bool("BPS", true));

    private double lastX, lastZ, speed;

    public Info() {
        super("Info", "FPS, ping, speed in the bottom-right", Category.INFO, true);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        double dx = mc.player.getX() - lastX;
        double dz = mc.player.getZ() - lastZ;
        speed += (Math.sqrt(dx * dx + dz * dz) * 20.0 - speed) * 0.3;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    @Override
    public void onRender(DrawContext ctx) {
        List<String[]> items = new ArrayList<>();
        if (fps.get()) items.add(new String[]{"FPS", String.valueOf(mc.getCurrentFps())});
        if (ping.get() && mc.getNetworkHandler() != null && mc.player != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            items.add(new String[]{"Ping", (e == null ? 0 : e.getLatency()) + "ms"});
        }
        if (bps.get()) items.add(new String[]{"BPS", String.format(Locale.ROOT, "%.1f", speed)});
        if (items.isEmpty()) return;

        int w = Render2D.rowWidth(items) + 12;
        int h = 16;
        int px = mc.getWindow().getScaledWidth() - w - 6;
        int py = mc.getWindow().getScaledHeight() - h - 6;
        Render2D.panel(ctx, px, py, w, h, false);
        Render2D.row(ctx, px + 6, py + 4, items);
    }
}
