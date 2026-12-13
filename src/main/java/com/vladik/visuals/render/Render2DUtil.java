package com.vladik.visuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public final class Render2DUtil {
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    private Render2DUtil() {}

    // ===== кольори =====

    public static int withAlpha(int color, float mul) {
        int a = (int) (((color >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, mul)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 0xFF) * (1 - t) + ((b >>> 24) & 0xFF) * t);
        int ar = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int ag = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int ab = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    public static int hsvToRgb(float h, float s, float v) {
        h = h % 1f;
        if (h < 0) h += 1f;
        s = Math.max(0f, Math.min(1f, s));
        v = Math.max(0f, Math.min(1f, v));

        int i = (int) (h * 6);
        float f = h * 6 - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);

        int r, g, b;
        switch (i) {
            case 0 -> { r = (int) (v * 255); g = (int) (t * 255); b = (int) (p * 255); }
            case 1 -> { r = (int) (q * 255); g = (int) (v * 255); b = (int) (p * 255); }
            case 2 -> { r = (int) (p * 255); g = (int) (v * 255); b = (int) (t * 255); }
            case 3 -> { r = (int) (p * 255); g = (int) (q * 255); b = (int) (v * 255); }
            case 4 -> { r = (int) (t * 255); g = (int) (p * 255); b = (int) (v * 255); }
            default -> { r = (int) (v * 255); g = (int) (p * 255); b = (int) (q * 255); }
        }
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    // ===== піксельний режим =====

    public static void beginPixels(DrawContext ctx) {
        float s = (float) (1.0 / MC.getWindow().getScaleFactor());
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(s, s);
    }

    public static void endPixels(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
    }

    public static int screenW() { return MC.getWindow().getFramebufferWidth(); }
    public static int screenH() { return MC.getWindow().getFramebufferHeight(); }

    public static float guiScale() {
        return (float) MC.getWindow().getScaleFactor();
    }

    // ===== фігури =====

    public static void rect(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + h, color);
    }

    private static int inset(int d, int size, float r) {
        int e = Math.min(d, size - 1 - d);
        if (e >= r) return 0;
        double dy = r - e - 0.5;
        double v = r * r - dy * dy;
        if (v < 0) return (int) Math.ceil(r);
        return (int) Math.ceil(r - Math.sqrt(v));
    }

    private static float clampRadius(int w, int h, float r) {
        return Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
    }

    /** Швидкий заокруглений прямокутник: рядки з однаковим відступом об'єднуються в один fill. */
    private static void rr(DrawContext ctx, int x, int y, int w, int h, float radius, int color, boolean aa) {
        if (w <= 0 || h <= 0) return;
        float r = clampRadius(w, h, radius);
        int edge = Math.min((int) Math.ceil(r), h / 2);
        int soft = aa ? withAlpha(color, 0.45f) : 0;

        int row = 0;
        while (row < edge) {
            int in = inset(row, h, r);
            int end = row + 1;
            while (end < edge && inset(end, h, r) == in) end++;

            ctx.fill(x + in, y + row, x + w - in, y + end, color);
            ctx.fill(x + in, y + h - end, x + w - in, y + h - row, color);
            if (aa && in > 0) {
                ctx.fill(x + in - 1, y + row, x + in, y + end, soft);
                ctx.fill(x + w - in, y + row, x + w - in + 1, y + end, soft);
                ctx.fill(x + in - 1, y + h - end, x + in, y + h - row, soft);
                ctx.fill(x + w - in, y + h - end, x + w - in + 1, y + h - row, soft);
            }
            row = end;
        }
        if (h - 2 * edge > 0) {
            ctx.fill(x, y + edge, x + w, y + h - edge, color);
        }
    }

    public static void roundedRect(DrawContext ctx, int x, int y, int w, int h, float radius, int color) {
        rr(ctx, x, y, w, h, radius, color, true);
    }

    public static void roundedGradient(DrawContext ctx, int x, int y, int w, int h,
                                       float radius, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        float r = clampRadius(w, h, radius);
        for (int row = 0; row < h; row++) {
            int in = inset(row, h, r);
            int color = lerpColor(top, bottom, h <= 1 ? 0f : row / (float) (h - 1));
            ctx.fill(x + in, y + row, x + w - in, y + row + 1, color);
        }
    }

    public static void roundedGradientH(DrawContext ctx, int x, int y, int w, int h,
                                        float radius, int left, int right) {
        if (w <= 0 || h <= 0) return;
        float r = clampRadius(w, h, radius);
        int col = 0;
        while (col < w) {
            boolean edge = col < r + 1 || col >= w - r - 1;
            int end = Math.min(w, col + (edge ? 1 : 4));
            int in = inset(col, w, r);
            float t = w <= 1 ? 0f : (col + (end - col) / 2f) / (w - 1);
            ctx.fill(x + col, y + in, x + end, y + h - in, lerpColor(left, right, t));
            col = end;
        }
    }

    /** Дешеве м'яке світіння: 3 шари без згладжування. */
    public static void glow(DrawContext ctx, int x, int y, int w, int h,
                            float radius, int spread, int color) {
        int layers = Math.min(3, spread);
        for (int l = layers; l >= 1; l--) {
            int d = Math.round(spread * l / (float) layers);
            float k = 0.28f * (1f - (l - 1) / (float) layers);
            rr(ctx, x - d, y - d, w + d * 2, h + d * 2, radius + d, withAlpha(color, k), false);
        }
    }

    // ===== текст і предмети =====

    public static void textS(DrawContext ctx, String text, float x, float y, int color, float scale) {
        if (((color >>> 24) & 0xFF) < 4) return;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(MC.textRenderer, text, 0, 0, color, false);
        ctx.getMatrices().popMatrix();
    }

    public static int textWidthS(String text, float scale) {
        return Math.round(MC.textRenderer.getWidth(text) * scale);
    }

    public static void item(DrawContext ctx, ItemStack stack, int x, int y, int size) {
        if (stack == null || stack.isEmpty()) return;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(size / 16f, size / 16f);
        ctx.drawItem(stack, 0, 0);
        ctx.getMatrices().popMatrix();
    }
}