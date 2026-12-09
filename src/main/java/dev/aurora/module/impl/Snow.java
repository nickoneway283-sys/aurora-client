package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Colors;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.render.Render2D;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Поле частиц вокруг игрока (снег, сердечки, звёзды и т.д.) в режимах Simple / Bounce / Rise. */
public class Snow extends Module {
    private final Setting.Mode mode = add(new Setting.Mode("Mode", 0, "Simple", "Bounce", "Rise"));
    private final Setting.Mode shape = add(new Setting.Mode("Shape", 2, "Hearts", "Stars", "Snowflakes", "Orbs", "Circle",
            "Skull", "Cross", "Diamond", "Lightning", "Crown", "Flower", "Dollar"));
    private final Setting.Num amount = add(new Setting.Num("Amount", 250, 50, 800, 50));
    private final Setting.Num speed = add(new Setting.Num("Speed", 0.4, 0.05, 2.0, 0.05));
    private final Setting.Bool theme = add(new Setting.Bool("Theme color", false));
    private final Setting.ColorPick color = add(new Setting.ColorPick("Color", 0xFFFFFFFF));

    private static final String[] FLAKE = {"..#..", "#.#.#", ".###.", "#.#.#", "..#.."};
    private static final String[] CROSS = {".##.", ".##.", "####", "####", ".##.", ".##."};
    private static final String[] BOLT = {"..##", ".##.", "####", ".##.", ".#..", "#..."};
    private static final String[] CROWN = {"#.#.#", "#####", "#####"};
    private static final String[] FLOWER = {".#.#.", "#####", ".#o#.", "#####", ".#.#."};
    private static final String[] DOLLAR = {".###.", "#.#..", ".###.", "..#.#", ".###."};
    private static final String[] ORB = {".#.", "###", ".#."};

    private static final class P {
        double x, y, z, mx, my, mz, px, py, pz;
        int age, max;
        long born;
    }

    private final List<P> list = new ArrayList<>();
    private final Random rnd = new Random();

    public Snow() {
        super("Snow", "Падающие частицы вокруг игрока: снег, сердца, звёзды", Category.WORLD, false);
        color.visible = () -> !theme.get();
    }

    @Override
    public void onDisable() {
        list.clear();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;
        double sp = mode.index() == 1 ? 0.05 : speed.get() * 0.12;
        int need = (int) amount.get() - list.size();
        for (int i = 0; i < Math.min(need, 40); i++) {
            P p = new P();
            p.x = mc.player.getX() + (rnd.nextDouble() * 2 - 1) * 24;
            p.y = mc.player.getY() + (rnd.nextDouble() * 2 - 0.4) * (mode.index() == 2 ? 10 : 16);
            p.z = mc.player.getZ() + (rnd.nextDouble() * 2 - 1) * 24;
            p.mx = (rnd.nextDouble() * 2 - 1) * sp;
            p.my = (rnd.nextDouble() * 2 - 1) * 0.02;
            p.mz = (rnd.nextDouble() * 2 - 1) * sp;
            p.max = p.age = 120 + rnd.nextInt(80);
            p.age -= rnd.nextInt(100);
            p.born = System.currentTimeMillis();
            p.px = p.x; p.py = p.y; p.pz = p.z;
            list.add(p);
        }
        int m = mode.index();
        for (P p : list) {
            p.px = p.x; p.py = p.y; p.pz = p.z;
            p.age--;
            if (m == 1) { // Bounce
                p.my -= 0.0008 * speed.get();
                double nx = p.x + p.mx, ny = p.y + p.my, nz = p.z + p.mz;
                if (!mc.world.getBlockState(BlockPos.ofFloored(nx, ny, nz)).isAir()) {
                    if (!mc.world.getBlockState(BlockPos.ofFloored(p.x, ny, p.z)).isAir()) p.my = -p.my * 0.8;
                    else { p.mx = 0; p.mz = 0; }
                    ny = p.y + p.my;
                    nx = p.x; nz = p.z;
                }
                p.x = nx; p.y = ny; p.z = nz;
            } else {
                p.x += p.mx; p.y += p.my; p.z += p.mz;
                if (m == 0) {
                    p.mx *= 0.9; p.my = p.my * 0.9 - 0.001 * speed.get(); p.mz *= 0.9;
                } else {
                    p.mx = 0; p.mz = 0; p.my += 0.004 * speed.get();
                }
            }
        }
        list.removeIf(p -> p.age < 0 || mc.player.squaredDistanceTo(p.x, p.y, p.z) > 4096);
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (list.isEmpty()) return;
        float td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;
        for (P p : list) {
            double lt = Math.min(1.0, (System.currentTimeMillis() - p.born) / 5000.0);
            float fade = (float) Math.min(1.0, Math.min(p.age / 20.0, (1 - lt) * 3));
            if (fade <= 0.02f) continue;
            Vec3d pos = new Vec3d(p.px + (p.x - p.px) * td, p.py + (p.y - p.py) * td, p.pz + (p.z - p.pz) * td);
            float[] s = Projection.project(pos);
            if (s == null) continue;
            int col = Render2D.mulAlpha(Colors.of(theme, color, (float) (p.born % 1000) / 1000f), 0.9f * fade);
            float u = Projection.unit(pos);
            draw(ctx, s[0], s[1], u, col);
        }
    }

    private void draw(DrawContext ctx, float x, float y, float unit, int col) {
        String[] spr;
        switch (shape.index()) {
            case 0 -> spr = Overlay.HEART;
            case 1 -> spr = Overlay.STAR;
            case 2 -> spr = FLAKE;
            case 3 -> spr = ORB;
            case 5 -> spr = Overlay.SKULL;
            case 6 -> spr = CROSS;
            case 8 -> spr = BOLT;
            case 9 -> spr = CROWN;
            case 10 -> spr = FLOWER;
            case 11 -> spr = DOLLAR;
            default -> spr = null;
        }
        if (spr == null) { // Circle / Diamond
            int r = Math.max(1, Math.min(4, Math.round(unit * 0.05f)));
            if (shape.index() == 4) Overlay.diamond(ctx, x, y, r, col);
            else Overlay.diamond(ctx, x, y, r + 1, col);
            return;
        }
        int cell = Math.max(1, Math.min(3, Math.round(unit * 0.35f / spr[0].length())));
        Overlay.sprite(ctx, spr, x, y, cell, col, Render2D.mulAlpha(col, 0.5f));
    }
}
