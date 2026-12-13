package com.vladik.visuals.render;

import com.vladik.visuals.VladikVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.lang.reflect.Field;

/** Проєкція точок світу на екран за поточною камерою (для власних 3D-ефектів). */
public final class Projector {
    private static double cx, cy, cz;
    private static double rx, rz, ux, uy, uz, fx, fy, fz;
    private static double tanHalf, aspect, W, H;
    private static float partial;

    private static Field fFov, fLastFov;
    private static boolean fovTried;

    private Projector() {}

    /** Оновлює камеру; викликати на початку малювання 3D-модуля. */
    public static boolean update() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return false;
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return false;

        partial = mc.getRenderTickCounter().getTickProgress(false);

        Vec3d p = cam.getCameraPos();
        cx = p.x; cy = p.y; cz = p.z;

        double yaw = Math.toRadians(cam.getYaw());
        double pitch = Math.toRadians(cam.getPitch());
        double sy = Math.sin(yaw), cyw = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);

        fx = -sy * cp; fy = -sp; fz = cyw * cp;      // вперед
        rx = -cyw;                rz = -sy;          // вправо
        ux = -sy * sp; uy = cp; uz = cyw * sp;       // вгору

        double fov = mc.options.getFov().getValue() * fovMultiplier(mc);
        tanHalf = Math.tan(Math.toRadians(fov) / 2.0);
        W = NVGRenderer.screenW();
        H = NVGRenderer.screenH();
        aspect = W / H;
        return true;
    }

    /** Реальний множник FOV (спринт, зілля): намагаємось прочитати з GameRenderer. */
    private static double fovMultiplier(MinecraftClient mc) {
        if (!fovTried) {
            fovTried = true;
            try {
                fFov = GameRenderer.class.getDeclaredField("fovMultiplier");
                fLastFov = GameRenderer.class.getDeclaredField("lastFovMultiplier");
                fFov.setAccessible(true);
                fLastFov.setAccessible(true);
            } catch (Throwable t) {
                fFov = null;
                VladikVisuals.LOGGER.warn("[3D] Не вдалося прочитати множник FOV, під час спринту ефекти можуть зсуватися");
            }
        }
        if (fFov == null) return 1.0;
        try {
            float cur = fFov.getFloat(mc.gameRenderer);
            float last = fLastFov.getFloat(mc.gameRenderer);
            return last + (cur - last) * partial;
        } catch (Throwable t) {
            return 1.0;
        }
    }

    public static float partial() { return partial; }

    /**
     * Проєктує точку світу. Повертає false, якщо вона позаду камери.
     * out[0], out[1] = піксель на екрані, out[2] = пікселів на 1 блок на цій відстані.
     */
    public static boolean project(double x, double y, double z, float[] out) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < 0.05) return false;
        double xc = dx * rx + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;
        double k = 1.0 / (zc * tanHalf);
        out[0] = (float) ((xc * k / aspect * 0.5 + 0.5) * W);
        out[1] = (float) ((0.5 - yc * k * 0.5) * H);
        out[2] = (float) (H * 0.5 * k);
        return true;
    }

    /**
     * Перевіряє, чи видима точка з позиції камери (не перекрита блоками).
     * Використовує raycast від камери до точки.
     */
    public static boolean isVisible(double x, double y, double z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return true; // Якщо світу немає - вважаємо видимим

        Vec3d start = new Vec3d(cx, cy, cz);
        Vec3d end = new Vec3d(x, y, z);

        // Raycast ігноруючи рідини, перевіряючи блоки
        net.minecraft.world.RaycastContext ctx = new net.minecraft.world.RaycastContext(
                start, end,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                mc.player
        );
        HitResult hit = mc.world.raycast(ctx);

        // Якщо промінь влучив у блок ДО точки - точка за блоком
        if (hit.getType() == HitResult.Type.BLOCK) {
            double hitDistSq = hit.getPos().squaredDistanceTo(start);
            double targetDistSq = end.squaredDistanceTo(start);
            return hitDistSq >= targetDistSq - 0.01; // Невеликий допуск
        }
        return true; // Не влучило в жоден блок - видима
    }

    /**
     * Проєктує точку з перевіркою видимості. Повертає false, якщо позаду камери АБО за блоком.
     */
    public static boolean projectVisible(double x, double y, double z, float[] out) {
        if (!project(x, y, z, out)) return false;
        return isVisible(x, y, z);
    }
}