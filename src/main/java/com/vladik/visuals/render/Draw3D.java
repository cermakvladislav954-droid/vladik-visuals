package com.vladik.visuals.render;

/** Допоміжні функції для 3D-ефектів на NanoVG. */
public final class Draw3D {
    private static final float[] T = new float[3];

    private Draw3D() {}

    /** Світна лінія з 3 шарів (ореол, світіння, ядро). Викликай в additive-режимі. */
    public static void glowLine(float x1, float y1, float x2, float y2, float w, int color, float alpha) {
        NVGRenderer.line(x1, y1, x2, y2, w * 3.2f, Render2DUtil.withAlpha(color, 0.10f * alpha));
        NVGRenderer.line(x1, y1, x2, y2, w * 1.6f, Render2DUtil.withAlpha(color, 0.26f * alpha));
        NVGRenderer.line(x1, y1, x2, y2, w * 0.7f,
                Render2DUtil.withAlpha(Render2DUtil.lerpColor(color, 0xFFFFFFFF, 0.4f), 0.95f * alpha));
    }

    /** Екранний прямокутник навколо AABB (out: x0, y0, x1, y1). false, якщо будь-який кут позаду камери. */
    public static boolean screenRect(double minX, double minY, double minZ,
                                     double maxX, double maxY, double maxZ, float[] out) {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? minX : maxX;
            double y = (i & 2) == 0 ? minY : maxY;
            double z = (i & 4) == 0 ? minZ : maxZ;
            if (!Projector.project(x, y, z, T)) return false;
            x0 = Math.min(x0, T[0]);
            y0 = Math.min(y0, T[1]);
            x1 = Math.max(x1, T[0]);
            y1 = Math.max(y1, T[1]);
        }
        out[0] = x0; out[1] = y0; out[2] = x1; out[3] = y1;
        return true;
    }
}