package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;

public class ChinaHat extends Module {
    private static final int SEG = 36;

    private final NumberSetting radius = add(new NumberSetting("Radius", 0.62, 0.3, 1.0, 0.02));
    private final NumberSetting height = add(new NumberSetting("Height", 0.34, 0.15, 0.7, 0.01));
    private final NumberSetting opacity = add(new NumberSetting("Opacity", 0.4, 0.1, 0.9, 0.05));
    private final BooleanSetting rainbow = add(new BooleanSetting("Rainbow", false));
    private final BooleanSetting firstPerson = add(new BooleanSetting("First person", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final float[] bx = new float[SEG + 1], by = new float[SEG + 1];
    private final boolean[] vis = new boolean[SEG + 1];
    private final float[] tmp = new float[3], ap = new float[3];

    public ChinaHat() {
        super("ChinaHat", "Прозорий капелюх над головою", Category.PLAYER);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    private int colorAt(int i, float timeSec, int acc) {
        float u = i / (float) SEG;
        if (rainbow.isEnabled()) {
            return Color.HSBtoRGB((u + timeSec * 0.1f) % 1f, 0.55f, 1f) | 0xFF000000;
        }
        float k = 0.5f + 0.5f * (float) Math.sin(u * Math.PI * 4 + timeSec * 1.5);
        return Render2DUtil.lerpColor(acc, Theme.accent2(), k);
    }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        if (mc.options.getPerspective().isFirstPerson() && !firstPerson.isEnabled()) return;
        if (!Projector.update()) return;

        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float timeSec = System.currentTimeMillis() / 1000f;
        int acc = accent.getValue() | 0xFF000000;

        Vec3d p = mc.player.getLerpedPos(Projector.partial());
        double baseY = p.y + mc.player.getHeight() - 0.05;
        double apexY = baseY + height.getValue();
        double r = radius.getValue();

        if (!Projector.project(p.x, apexY, p.z, ap)) return;
        for (int i = 0; i <= SEG; i++) {
            double ang = i * (Math.PI * 2 / SEG) + timeSec * 0.25;
            vis[i] = Projector.project(p.x + Math.cos(ang) * r, baseY, p.z + Math.sin(ang) * r, tmp);
            bx[i] = tmp[0];
            by[i] = tmp[1];
        }

        // напівпрозоре тіло конуса
        for (int i = 0; i < SEG; i++) {
            if (!vis[i] || !vis[i + 1]) continue;
            NVGRenderer.pathBegin();
            NVGRenderer.pathMove(ap[0], ap[1]);
            NVGRenderer.pathLine(bx[i], by[i]);
            NVGRenderer.pathLine(bx[i + 1], by[i + 1]);
            NVGRenderer.pathClose();
            NVGRenderer.pathFill(Render2DUtil.withAlpha(colorAt(i, timeSec, acc), opacity.getFloat() * master));
        }

        // світний обідок
        NVGRenderer.additive(true);
        for (int pass = 0; pass < 3; pass++) {
            float pw = (pass == 0 ? 9f : pass == 1 ? 4f : 1.8f) * S;
            float pa = pass == 0 ? 0.10f : pass == 1 ? 0.28f : 0.95f;
            for (int i = 0; i < SEG; i++) {
                if (!vis[i] || !vis[i + 1]) continue;
                int col = colorAt(i, timeSec, acc);
                if (pass == 2) col = Render2DUtil.lerpColor(col, 0xFFFFFFFF, 0.4f);
                NVGRenderer.line(bx[i], by[i], bx[i + 1], by[i + 1], pw, Render2DUtil.withAlpha(col, pa * master));
            }
        }
        NVGRenderer.additive(false);
    }
}