package dev.aurora.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

/**
 * Проекция мировых точек на экран (без доступа к матрицам рендера мира).
 * Камера считается от позиции и поворота игрока; поправки FOV от спринта/зелий не учитываются.
 */
public final class Projection {
    private static Vec3d cam, f, r, u;
    private static double scale, cx, cy, xs = 1.0;

    private Projection() {}

    public static Vec3d dir(float yawDeg, float pitchDeg) {
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        return new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    public static boolean begin(float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return false;
        Vec3d base = mc.player.getLerpedPos(td);
        Vec3d eye = base.add(0, mc.player.getEyeHeight(mc.player.getPose()), 0);
        Vec3d look = dir(mc.player.getYaw(td), mc.player.getPitch(td));
        Perspective p = mc.options.getPerspective();
        if (p.isFirstPerson()) {
            cam = eye;
            f = look;
        } else if (p.isFrontView()) {
            cam = eye.add(look.multiply(4.0));
            f = look.multiply(-1);
        } else {
            cam = eye.subtract(look.multiply(4.0));
            f = look;
        }
        double hl = Math.sqrt(f.x * f.x + f.z * f.z);
        r = hl < 1e-4 ? new Vec3d(1, 0, 0) : new Vec3d(-f.z / hl, 0, f.x / hl);
        u = r.crossProduct(f);
        double fov = Math.toRadians(mc.options.getFov().getValue());
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        scale = (h / 2.0) / Math.tan(fov / 2.0);
        cx = w / 2.0;
        cy = h / 2.0;
        xs = dev.aurora.module.impl.AspectRatio.factor();
        return true;
    }

    /** Размер одного блока в экранных пикселях на глубине точки (0, если точка позади камеры). */
    public static float unit(Vec3d p) {
        double z = p.subtract(cam).dotProduct(f);
        return z < 0.1 ? 0f : (float) (scale / z);
    }

    public static boolean thirdPerson() {
        return !MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
    }

    /** Экранные координаты точки или null, если она позади камеры. */
    public static float[] project(Vec3d p) {
        Vec3d d = p.subtract(cam);
        double z = d.dotProduct(f);
        if (z < 0.1) return null;
        double x = d.dotProduct(r), y = d.dotProduct(u);
        return new float[]{(float) (cx + x / z * scale * xs), (float) (cy - y / z * scale)};
    }

    private static float[] projectClamped(Vec3d p) {
        Vec3d d = p.subtract(cam);
        double z = Math.max(0.1, d.dotProduct(f));
        double x = d.dotProduct(r), y = d.dotProduct(u);
        return new float[]{(float) (cx + x / z * scale * xs), (float) (cy - y / z * scale)};
    }

    /** Отрезок, обрезанный по ближней плоскости: {x1, y1, x2, y2} или null, если он целиком позади камеры. */
    public static float[] segment(Vec3d a, Vec3d b) {
        double da = a.subtract(cam).dotProduct(f) - 0.1, db = b.subtract(cam).dotProduct(f) - 0.1;
        if (da < 0 && db < 0) return null;
        Vec3d pa = a, pb = b;
        if (da < 0) pa = a.add(b.subtract(a).multiply(da / (da - db)));
        else if (db < 0) pb = a.add(b.subtract(a).multiply(da / (da - db)));
        float[] s1 = projectClamped(pa), s2 = projectClamped(pb);
        return new float[]{s1[0], s1[1], s2[0], s2[1]};
    }

    /** Многоугольник в экранных координатах с обрезкой по ближней плоскости. */
    public static float[][] polygon(java.util.List<Vec3d> pts) {
        java.util.List<Vec3d> out = new java.util.ArrayList<>();
        int n = pts.size();
        for (int i = 0; i < n; i++) {
            Vec3d a = pts.get(i), b = pts.get((i + 1) % n);
            double da = a.subtract(cam).dotProduct(f) - 0.1, db = b.subtract(cam).dotProduct(f) - 0.1;
            if (da >= 0) out.add(a);
            if ((da >= 0) != (db >= 0)) out.add(a.add(b.subtract(a).multiply(da / (da - db))));
        }
        float[][] res = new float[out.size()][];
        for (int i = 0; i < res.length; i++) res[i] = projectClamped(out.get(i));
        return res;
    }
}
