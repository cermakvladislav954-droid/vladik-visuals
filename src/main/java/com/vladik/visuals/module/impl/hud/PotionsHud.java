package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.gui.HudEditor;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Theme;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.List;

public class PotionsHud extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private final BooleanSetting showTime = add(new BooleanSetting("Time", true));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    public PotionsHud() {
        super("Potions", "Активні ефекти зіллів", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    private static String fmtTime(int sec) {
        return sec >= 60 ? (sec / 60) + "m" + (sec % 60) + "s" : sec + "s";
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty() && !HudEditor.isEditing()) return;

        float S = NVGRenderer.scale();
        float fs = 15f * S, hfs = 17f * S;
        float rowH = 32f * S, headH = 46f * S;
        float w = 210f * S;
        int acc = accent.getValue() | 0xFF000000;

        List<String[]> rows = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (StatusEffectInstance e : list) {
            String name = e.getEffectType().value().getName().getString();
            int lvl = e.getAmplifier() + 1;
            if (lvl > 1) name += " " + (lvl < ROMAN.length ? ROMAN[lvl] : String.valueOf(lvl));
            String time = e.isInfinite() ? "inf" : fmtTime(e.getDuration() / 20);
            rows.add(new String[]{name, time});
            colors.add(e.getEffectType().value().getColor() | 0xFF000000);
            w = Math.max(w, 40f * S + NVGRenderer.textWidth(REG, fs, name) + 36f * S
                    + NVGRenderer.textWidth(REG, fs, time) + 20f * S);
        }
        int count = Math.max(1, rows.size());
        float h = headH + count * rowH + 12f * S;

        float x = 24f * S + hudOffX;
        float y = NVGRenderer.screenH() / 2f - h / 2f + hudOffY;
        setBounds((int) x, (int) y, (int) w, (int) h);

        NVGRenderer.alpha(a);
        NVGRenderer.panel(x, y, w, h, 16f * S, S);
        NVGRenderer.roundedGradient(x + 16f * S, y + 16f * S, 4f * S, 16f * S, 2f * S, acc, Theme.accent2());
        NVGRenderer.text(BOLD, hfs, "Potions", x + 30f * S, y + 24f * S, Theme.TEXT);

        if (rows.isEmpty()) {
            NVGRenderer.text(REG, fs, "No active effects", x + 20f * S, y + headH + rowH / 2f, Theme.TEXT_DIM);
        }
        for (int i = 0; i < rows.size(); i++) {
            float ry = y + headH + i * rowH + rowH / 2f;
            NVGRenderer.roundedRect(x + 18f * S, ry - 9f * S, 3f * S, 18f * S, 1.5f * S, colors.get(i));
            NVGRenderer.text(REG, fs, rows.get(i)[0], x + 30f * S, ry, Theme.TEXT);
            if (showTime.isEnabled()) {
                NVGRenderer.textRight(REG, fs, rows.get(i)[1], x + w - 18f * S, ry, Theme.TEXT_MID);
            }
        }
        NVGRenderer.alpha(1f);
    }
}