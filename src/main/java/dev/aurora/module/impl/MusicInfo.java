package dev.aurora.module.impl;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.aurora.hud.HudLayout;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;

/**
 * Виджет «Сейчас играет». Данные берутся из системного медиаплеера через библиотеку mediaplayerinfo
 * (dev.redstones.mediaplayerinfo). Если библиотеки в моде нет — показывается пустая карточка.
 */
public class MusicInfo extends Module {
    private final ExecutorService exec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "catvisuals-media");
        t.setDaemon(true);
        return t;
    });

    private volatile String title = "", artist = "";
    private volatile boolean playing;
    private volatile long duration, position;
    private volatile boolean libMissing;
    private long lastData;
    private final Animation vis = new Animation(0, 12);
    private final Animation prog = new Animation(0, 12);

    public MusicInfo() {
        super("MusicInfo", "Название и прогресс трека из системного плеера", Category.HUD, false);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.player.age % 10 != 0) return;
        exec.execute(() -> {
            try {
                Class<?> api = Class.forName("dev.redstones.mediaplayerinfo.MediaPlayerInfo");
                Object inst = api.getField("Instance").get(null);
                Object sessions = api.getMethod("getMediaSessions").invoke(inst);
                if (!(sessions instanceof Collection<?> col) || col.isEmpty()) return;
                for (Object s : col) {
                    Object info = s.getClass().getMethod("getMedia").invoke(s);
                    if (info == null) continue;
                    String t = str(info, "getTitle"), a = str(info, "getArtist");
                    boolean pl = (Boolean) call(info, "getPlaying");
                    if (t.isEmpty() && a.isEmpty() && !pl) continue;
                    title = t;
                    artist = a;
                    playing = pl;
                    duration = ((Number) call(info, "getDuration")).longValue();
                    position = ((Number) call(info, "getPosition")).longValue();
                    lastData = System.currentTimeMillis();
                    if (pl) break;
                }
            } catch (ClassNotFoundException e) {
                libMissing = true;
            } catch (Throwable ignored) {
            }
        });
    }

    private static Object call(Object o, String m) throws Exception {
        Method me = o.getClass().getMethod(m);
        return me.invoke(o);
    }

    private static String str(Object o, String m) throws Exception {
        Object v = call(o, m);
        return v == null ? "" : v.toString();
    }

    @Override
    public void onRender(DrawContext ctx) {
        boolean active = System.currentTimeMillis() - lastData < 5000 || playing;
        vis.setTarget(active || HudLayout.editing() ? 1f : 0f);
        float v = vis.get();
        if (v < 0.02f) return;

        int w = 110, h = 62;
        int[] pos = HudLayout.place("music", 6, 140, w, h);
        int x = pos[0], y = pos[1];
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + w / 2f, y + h / 2f);
        ctx.getMatrices().scale(v, v);
        ctx.getMatrices().translate(-(x + w / 2f), -(y + h / 2f));

        Render2D.roundRect(ctx, x, y, w, h, 7, 0xDC0F0F14);
        Render2D.roundRectGradient(ctx, x + 6, y + 6, 24, 24, 5, Theme.accent(0f), Theme.accent(0.5f), false);
        ctx.fill(x + 15, y + 12, x + 17, y + 24, 0xFF14101C);   // нота
        ctx.fill(x + 17, y + 12, x + 23, y + 14, 0xFF14101C);

        String t = title.isEmpty() ? (libMissing ? "Нет библиотеки" : "—") : title;
        String a = artist.isEmpty() ? "—" : artist;
        Render2D.text(ctx, clip(t, w - 42), x + 36, y + 8, Theme.TEXT);
        Render2D.text(ctx, clip(a, w - 42), x + 36, y + 20, Theme.DIM);

        // кнопки ◀ ❚❚/▶ ▶
        int cy = y + 38, cx = x + w / 2;
        int ac = Theme.accent(0f);
        ctx.fill(cx - 24, cy, cx - 22, cy + 8, ac);
        for (int i = 0; i < 4; i++) ctx.fill(cx - 22 + i, cy + 4 - (3 - i), cx - 21 + i, cy + 4 + (3 - i) + 1, ac);
        if (playing) {
            ctx.fill(cx - 3, cy, cx - 1, cy + 8, ac);
            ctx.fill(cx + 1, cy, cx + 3, cy + 8, ac);
        } else {
            for (int i = 0; i < 4; i++) ctx.fill(cx - 2 + i, cy + i, cx - 1 + i, cy + 8 - i, ac);
        }
        for (int i = 0; i < 4; i++) ctx.fill(cx + 21 - i, cy + 4 - (3 - i), cx + 22 - i, cy + 4 + (3 - i) + 1, ac);
        ctx.fill(cx + 22, cy, cx + 24, cy + 8, ac);

        prog.setTarget(duration > 0 ? Math.min(1f, position / (float) duration) : 0f);
        int bx = x + 8, by = y + h - 10, bw = w - 16;
        Render2D.roundRect(ctx, bx, by, bw, 3, 1, 0x40FFFFFF);
        int fw = (int) (bw * prog.get());
        if (fw > 0) Render2D.roundRect(ctx, bx, by, Math.max(2, fw), 3, 1, ac);
        ctx.getMatrices().popMatrix();
    }

    private static String clip(String s, int max) {
        while (s.length() > 1 && Render2D.textWidth(s) > max) s = s.substring(0, s.length() - 1);
        return s;
    }
}
