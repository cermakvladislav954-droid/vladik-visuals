package com.vladik.visuals.gui;

import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;

final class Ui {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private Ui() {}

    /** Скляне текстове поле з курсором. */
    static void field(float x, float y, float w, float h, String text, String placeholder, boolean focused, float S) {
        float r = h / 2f;
        NVGRenderer.roundedRect(x, y, w, h, r, focused ? 0x2EFFFFFF : 0x1AFFFFFF);
        NVGRenderer.roundedOutline(x, y, w, h, r, Math.max(1f, S),
                focused ? Render2DUtil.withAlpha(Theme.accent2(), 0.9f) : 0x26FFFFFF);

        float fs = 15f * S, tx = x + 16f * S, cy = y + h / 2f, maxW = w - 32f * S;
        String shown = text == null ? "" : text;
        while (shown.length() > 1 && NVGRenderer.textWidth(REG, fs, shown) > maxW) shown = shown.substring(1);

        if (shown.isEmpty()) {
            NVGRenderer.text(REG, fs, placeholder, tx, cy, Theme.TEXT_DIM);
        } else {
            NVGRenderer.text(REG, fs, shown, tx, cy, Theme.TEXT);
        }
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            float cw = shown.isEmpty() ? 0f : NVGRenderer.textWidth(REG, fs, shown);
            NVGRenderer.roundedRect(tx + cw + 2f * S, cy - 9f * S, Math.max(1f, S * 1.3f), 18f * S, 1f, 0xFFFFFFFF);
        }
    }

    /** Кнопка-пігулка. hover = 0..1. */
    static void pill(float x, float y, float w, float h, String label, boolean primary, float hover, float S) {
        float r = h / 2f;
        if (primary) {
            NVGRenderer.roundedGradientDiag(x, y, w, h, r,
                    Render2DUtil.lerpColor(Render2DUtil.withAlpha(Theme.accent(), 0.85f), Theme.accent2(), hover),
                    Render2DUtil.lerpColor(Render2DUtil.withAlpha(Theme.accent2(), 0.85f), 0xFFB9A6FF, hover));
        } else {
            NVGRenderer.roundedRect(x, y, w, h, r, Render2DUtil.lerpColor(0x1FFFFFFF, 0x3DFFFFFF, hover));
            NVGRenderer.roundedOutline(x, y, w, h, r, Math.max(1f, S), 0x22FFFFFF);
        }
        NVGRenderer.textCentered(BOLD, 14f * S, label, x + w / 2f, y + h / 2f, 0xFFFFFFFF);
    }

    /** Кнопка з детекцією наведення та кліку. Повертає true якщо клікнули. */
    static boolean button(String id, String label, float x, float y, float w, float h, boolean primary,
                          float hover, float S, boolean leftClick, int mx, int my,
                          float clipTop, float clipBottom) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my <= clipBottom;
        pill(x, y, w, h, label, primary, hov ? hover : 0f, S);
        return hov && leftClick;
    }
}