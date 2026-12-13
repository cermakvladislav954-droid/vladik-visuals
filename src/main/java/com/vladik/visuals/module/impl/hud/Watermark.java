package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import com.vladik.visuals.config.AltManager;

public class Watermark extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final BooleanSetting showName = add(new BooleanSetting("Nickname", true));
    private final BooleanSetting showPing = add(new BooleanSetting("Ping", true));
    private final BooleanSetting showFps = add(new BooleanSetting("FPS", true));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final AnimationUtil.Smooth width = new AnimationUtil.Smooth(0f, 14f);
    private final AnimationUtil.Smooth fpsShown = new AnimationUtil.Smooth(60f, 6f);
    private boolean first = true;

    public Watermark() {
        super("Watermark", "Компактна плашка з ніком, пінгом і FPS", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float fs = 15f * S, fsSmall = 13f * S;

        String brand = "Vladik";
        String user = AltManager.currentUsername();
        int ping = 0;
        if (mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) ping = entry.getLatency();
        }
        if (first) fpsShown.set(mc.getCurrentFps());
        int fps = Math.round(fpsShown.update(mc.getCurrentFps()));

        boolean nameOn = showName.isEnabled(), pingOn = showPing.isEnabled(), fpsOn = showFps.isEnabled();
        float h = 40f * S, pad = 12f * S, tile = 26f * S, gap = 16f * S, unitGap = 4f * S;

        float brandW = NVGRenderer.textWidth(BOLD, fs, brand);
        float userW = NVGRenderer.textWidth(REG, fs, user);
        float slotPing = NVGRenderer.textWidth(REG, fs, "000");
        float slotFps = NVGRenderer.textWidth(REG, fs, "0000");
        float unitMs = NVGRenderer.textWidth(REG, fsSmall, "ms");
        float unitFps = NVGRenderer.textWidth(REG, fsSmall, "fps");

        float target = pad + tile + 10f * S + brandW + pad;
        if (nameOn) target += gap + userW;
        if (pingOn) target += gap + slotPing + unitGap + unitMs;
        if (fpsOn) target += gap + slotFps + unitGap + unitFps;

        if (first) {
            width.set(target);
            first = false;
        }
        float w = width.update(target);

        float x = (NVGRenderer.screenW() - w) / 2f + hudOffX;
        float baseY = 22f * S + hudOffY;
        setBounds((int) x, (int) baseY, (int) w, (int) h);
        float y = baseY - (1f - a) * 14f * S;
        float r = h / 2f;
        int acc = accent.getValue() | 0xFF000000;
        boolean purple = Theme.isPurple();

        NVGRenderer.alpha(a);
        NVGRenderer.shadow(x, y, w, h, r, 20f * S, 6f * S, 0x60000000);
        if (purple) NVGRenderer.glow(x, y, w, h, r, 16f * S, Render2DUtil.withAlpha(acc, 0.28f));
        NVGRenderer.roundedGradient(x, y, w, h, r, Theme.bgTop(), Theme.bgBottom());
        NVGRenderer.roundedOutline(x, y, w, h, r, Math.max(1f, S), Theme.outline());

        NVGRenderer.scissor(x, y, w, h);
        float cy = y + h / 2f;
        float cx = x + pad;

        // логотип: нейтральний у Glass, градієнтний у Purple
        if (purple) {
            NVGRenderer.roundedGradientDiag(cx, cy - tile / 2f, tile, tile, tile / 2f, acc, Theme.accent2());
        } else {
            NVGRenderer.roundedRect(cx, cy - tile / 2f, tile, tile, tile / 2f, 0x26FFFFFF);
            NVGRenderer.roundedOutline(cx, cy - tile / 2f, tile, tile, tile / 2f, Math.max(1f, S), 0x40FFFFFF);
        }
        NVGRenderer.textCentered(BOLD, 15f * S, "V", cx + tile / 2f, cy, 0xFFFFFFFF);
        cx += tile + 10f * S;

        NVGRenderer.text(BOLD, fs, brand, cx, cy, 0xFFFFFFFF);
        cx += brandW;

        if (nameOn) {
            cx = separator(cx, cy, gap, S);
            NVGRenderer.text(REG, fs, user, cx, cy, Theme.TEXT_MID);
            cx += userW;
        }
        if (pingOn) {
            cx = separator(cx, cy, gap, S);
            cx = metric(cx, cy, String.valueOf(ping), slotPing, "ms", unitMs, unitGap, fs, fsSmall);
        }
        if (fpsOn) {
            cx = separator(cx, cy, gap, S);
            metric(cx, cy, String.valueOf(fps), slotFps, "fps", unitFps, unitGap, fs, fsSmall);
        }

        NVGRenderer.resetScissor();
        NVGRenderer.alpha(1f);
    }

    /** Тонка вертикальна риска між секціями; повертає новий cx. */
    private float separator(float cx, float cy, float gap, float S) {
        NVGRenderer.roundedRect(cx + gap / 2f - 0.5f * S, cy - 8f * S, Math.max(1f, S), 16f * S, 0.5f * S, 0x2EFFFFFF);
        return cx + gap;
    }

    private float metric(float cx, float cy, String value, float slot, String unit, float unitW,
                         float unitGap, float fs, float fsSmall) {
        float rx = cx + slot;
        NVGRenderer.textRight(REG, fs, value, rx, cy, 0xFFFFFFFF);
        NVGRenderer.text(REG, fsSmall, unit, rx + unitGap, cy, Theme.TEXT_DIM);
        return rx + unitGap + unitW;
    }
}