package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ArrayListModule extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;

    private final ModeSetting side = add(new ModeSetting("Side", "Right", "Right", "Left"));
    private final NumberSetting opacity = add(new NumberSetting("Opacity", 0.8, 0.2, 1.0, 0.05));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    public ArrayListModule() {
        super("ArrayList", "Список увімкнених модулів", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float fs = 15f * S;
        int acc = accent.getValue() | 0xFF000000;

        List<Module> list = new ArrayList<>();
        for (Module m : VladikVisuals.getInstance().getModuleManager().getModules()) {
            if (m != this && (m.isEnabled() || m.toggleAnimation.get() > 0.01)) list.add(m);
        }
        list.sort(Comparator.comparingDouble((Module m) -> -NVGRenderer.textWidth(REG, fs, m.getName())));

        boolean right = side.is("Right");
        int sw = NVGRenderer.screenW();
        float startY = 14f * S + hudOffY;
        float y = startY;
        float minX = Float.MAX_VALUE, maxR = -Float.MAX_VALUE;

        for (Module m : list) {
            float an = (float) m.toggleAnimation.get() * master;
            float tw = NVGRenderer.textWidth(REG, fs, m.getName());
            float w = tw + 28f * S, h = 28f * S;
            float baseX = (right ? sw - 12f * S - w : 12f * S) + hudOffX;
            float slide = (1f - an) * (w + 16f * S);
            float x = right ? baseX + slide : baseX - slide;
            minX = Math.min(minX, baseX);
            maxR = Math.max(maxR, baseX + w);

            NVGRenderer.alpha(an);
            NVGRenderer.roundedRect(x, y, w, h, 9f * S, Theme.bgBottom());
            NVGRenderer.roundedGradient(right ? x + w - 5f * S : x + 2f * S, y + 6f * S, 3f * S, h - 12f * S,
                    1.5f * S, acc, Theme.accent2());
            NVGRenderer.text(REG, fs, m.getName(), x + (right ? 12f * S : 14f * S), y + h / 2f, 0xFFFFFFFF);
            y += (h + 5f * S) * an;
        }
        NVGRenderer.alpha(1f);

        if (minX == Float.MAX_VALUE) {
            setBounds((int) (sw - 12f * S - 120f * S + hudOffX), (int) startY, (int) (120f * S), (int) (28f * S));
        } else {
            setBounds((int) minX, (int) startY, (int) (maxR - minX), (int) Math.max(28f * S, y - startY));
        }
    }
}