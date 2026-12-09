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
}
