package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;

import java.util.HashMap;
import java.util.Map;

public class Keystrokes extends Module {
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final NumberSetting size = add(new NumberSetting("Size", 44, 30, 70, 1));
    private final BooleanSetting mouse = add(new BooleanSetting("Mouse buttons", true));
    private final BooleanSetting space = add(new BooleanSetting("Space", true));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final Map<String, Animation> anims = new HashMap<>();

    public Keystrokes() {
        super("Keystrokes", "Показує натиснуті клавіші", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    private void key(String id, boolean down, float x, float y, float w, float h, float S, float fs) {
        Animation an = anims.computeIfAbsent(id, k -> new Animation(Easing.EASE_OUT_CUBIC, 140));
        an.run(down ? 1.0 : 0.0);
        float t = (float) an.get();
        int acc = accent.getValue() | 0xFF000000;

        float sh = t * 2f * S;
        NVGRenderer.roundedRect(x + sh, y + sh, w - sh * 2f, h - sh * 2f, 10f * S,
                Render2DUtil.lerpColor(0xDD16141F, acc, t));
        NVGRenderer.roundedOutline(x + sh, y + sh, w - sh * 2f, h - sh * 2f, 10f * S, Math.max(1f, S),
                Render2DUtil.lerpColor(Theme.outline(), 0x55FFFFFF, t));
        NVGRenderer.textCentered(BOLD, fs, id, x + w / 2f, y + h / 2f,
                Render2DUtil.lerpColor(Theme.TEXT_MID, 0xFFFFFFFF, t));
    }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();

        float sz = size.getFloat() * S, g = 6f * S;
        float fs = sz * 0.36f;
        float blockW = sz * 3f + g * 2f;
        float blockH = sz * 2f + g;
        float mouseH = sz * 0.8f, spaceH = sz * 0.5f;
        if (mouse.isEnabled()) blockH += g + mouseH;
        if (space.isEnabled()) blockH += g + spaceH;

        float x = 24f * S + hudOffX;
        float y = NVGRenderer.screenH() - 24f * S - blockH + hudOffY;
        setBounds((int) x, (int) y, (int) blockW, (int) blockH);

        NVGRenderer.alpha(a);
        key("W", mc.options.forwardKey.isPressed(), x + sz + g, y, sz, sz, S, fs);
        float y2 = y + sz + g;
        key("A", mc.options.leftKey.isPressed(), x, y2, sz, sz, S, fs);
        key("S", mc.options.backKey.isPressed(), x + sz + g, y2, sz, sz, S, fs);
        key("D", mc.options.rightKey.isPressed(), x + (sz + g) * 2f, y2, sz, sz, S, fs);

        float y3 = y2 + sz + g;
        if (mouse.isEnabled()) {
            float half = (blockW - g) / 2f;
            key("LMB", mc.options.attackKey.isPressed(), x, y3, half, mouseH, S, fs * 0.85f);
            key("RMB", mc.options.useKey.isPressed(), x + half + g, y3, half, mouseH, S, fs * 0.85f);
            y3 += mouseH + g;
        }
        if (space.isEnabled()) {
            key("SPACE", mc.options.jumpKey.isPressed(), x, y3, blockW, spaceH, S, fs * 0.8f);
        }
        NVGRenderer.alpha(1f);
    }
}