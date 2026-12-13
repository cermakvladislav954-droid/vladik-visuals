package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.gui.HudEditor;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import com.vladik.visuals.util.KeyNames;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class KeybindsHud extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    public KeybindsHud() {
        super("Keybinds", "Список модулів із біндами", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();

        List<Module> bound = new ArrayList<>();
        for (Module m : VladikVisuals.getInstance().getModuleManager().getModules()) {
            if (m != this && m.getKey() != GLFW.GLFW_KEY_UNKNOWN) bound.add(m);
        }
        if (bound.isEmpty() && !HudEditor.isEditing()) return;

        float S = NVGRenderer.scale();
        float fs = 15f * S, hfs = 17f * S;
        float rowH = 32f * S, headH = 46f * S;
        float w = 200f * S;
        int acc = accent.getValue() | 0xFF000000;

        for (Module m : bound) {
            w = Math.max(w, 36f * S + NVGRenderer.textWidth(REG, fs, m.getName()) + 40f * S
                    + NVGRenderer.textWidth(BOLD, fs, KeyNames.of(m.getKey())) + 40f * S);
        }
        int count = Math.max(1, bound.size());
        float h = headH + count * rowH + 12f * S;

        float x = NVGRenderer.screenW() - 24f * S - w + hudOffX;
        float y = NVGRenderer.screenH() / 2f - h / 2f + hudOffY;
        setBounds((int) x, (int) y, (int) w, (int) h);

        NVGRenderer.alpha(a);
        NVGRenderer.panel(x, y, w, h, 16f * S, S);
        NVGRenderer.roundedGradient(x + 16f * S, y + 16f * S, 4f * S, 16f * S, 2f * S, acc, Theme.accent2());
        NVGRenderer.text(BOLD, hfs, "Keybinds", x + 30f * S, y + 24f * S, Theme.TEXT);

        if (bound.isEmpty()) {
            NVGRenderer.text(REG, fs, "No binds (RMB in menu)", x + 20f * S, y + headH + rowH / 2f, Theme.TEXT_DIM);
        }
        for (int i = 0; i < bound.size(); i++) {
            Module m = bound.get(i);
            float ry = y + headH + i * rowH + rowH / 2f;
            float en = (float) m.toggleAnimation.get();
            NVGRenderer.text(REG, fs, m.getName(), x + 20f * S, ry,
                    Render2DUtil.lerpColor(Theme.TEXT_DIM, Theme.TEXT, en));

            String k = KeyNames.of(m.getKey());
            float kw = NVGRenderer.textWidth(BOLD, fs, k) + 18f * S;
            NVGRenderer.roundedRect(x + w - 16f * S - kw, ry - 12f * S, kw, 24f * S, 8f * S,
                    Render2DUtil.lerpColor(0xFF1E1B2B, acc, en * 0.6f));
            NVGRenderer.textCentered(BOLD, fs, k, x + w - 16f * S - kw / 2f, ry, Theme.TEXT);
        }
        NVGRenderer.alpha(1f);
    }
}