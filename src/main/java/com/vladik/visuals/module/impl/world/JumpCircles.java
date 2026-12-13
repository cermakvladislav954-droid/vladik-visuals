package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;

import java.util.ArrayList;
import java.util.List;

public class JumpCircles extends Module {
    private static final int SEG = 48;

    private static final class Circle {
        final double x, y, z;
        final long born = System.currentTimeMillis();
        Circle(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    }

    private final NumberSetting radius = add(new NumberSetting("Radius", 1.8, 0.6, 4.0, 0.1));
    private final NumberSetting duration = add(new NumberSetting("Duration (s)", 1.2, 0.4, 3.0, 0.1));
    private final NumberSetting width = add(new NumberSetting("Width", 3.0, 1.0, 10.0, 0.5));
    private final BooleanSetting fill = add(new BooleanSetting("Fill", true));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final List<Circle> circles = new ArrayList<>();
    private boolean wasOnGround = true;
    private final float[] px = new float[SEG + 1], py = new float[SEG + 1];
    private final boolean[] vis = new boolean[SEG + 1];
    private final float[] tmp = new float[3];

    public JumpCircles() {
        super("JumpCircles", "Світні кола, що розходяться від стрибка", Category.WORLD);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        boolean g = mc.player.isOnGround();
        if (wasOnGround && !g && mc.player.getVelocity().y > 0.1) {
            circles.add(new Circle(mc.player.getX(), mc.player.getY() + 0.02, mc.player.getZ()));
            if (circles.size() > 12) circles.remove(0);
        }
        wasOnGround = g;
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (circles.isEmpty() || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        long now = System.currentTimeMillis();
        float lifeMs = duration.getFloat() * 1000f;
        circles.removeIf(c -> now - c.born > lifeMs);
        int acc = accent.getValue() | 0xFF000000;
        float timeSec = now / 1000f;

        NVGRenderer.additive(true);
        for (Circle c : circles) {
            float t = (now - c.born) / lifeMs;
            float e = AnimationUtil.easeOutCubic(t);
            float fade = (float) Math.pow(1f - t, 1.3) * master;
            double r = radius.getValue() * (0.12 + 0.88 * e);

            int visible = 0;
            for (int i = 0; i <= SEG; i++) {
                double ang = i * (Math.PI * 2 / SEG);
                vis[i] = Projector.project(c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r, tmp);
                px[i] = tmp[0];
                py[i] = tmp[1];
                if (vis[i]) visible++;
            }
            if (visible < 2) continue;

            if (fill.isEnabled() && visible == SEG + 1) {
                NVGRenderer.pathBegin();
                NVGRenderer.pathMove(px[0], py[0]);
                for (int i = 1; i < SEG; i++) NVGRenderer.pathLine(px[i], py[i]);
                NVGRenderer.pathClose();
                NVGRenderer.pathFill(Render2DUtil.withAlpha(acc, 0.10f * fade));
            }

            float w = width.getFloat() * S * (0.7f + 0.6f * (1f - t));
            for (int pass = 0; pass < 3; pass++) {
                float pw = pass == 0 ? w * 5f : pass == 1 ? w * 2.2f : w;
                float pa = pass == 0 ? 0.10f : pass == 1 ? 0.28f : 0.95f;
                for (int i = 0; i < SEG; i++) {
                    if (!vis[i] || !vis[i + 1]) continue;
                    float k = 0.5f + 0.5f * (float) Math.sin(i * (Math.PI * 2 / SEG) * 2 + timeSec * 2.0);
                    int col = Render2DUtil.lerpColor(acc, Theme.accent2(), k);
                    if (pass == 2) col = Render2DUtil.lerpColor(col, 0xFFFFFFFF, 0.35f);
                    NVGRenderer.line(px[i], py[i], px[i + 1], py[i + 1], pw, Render2DUtil.withAlpha(col, pa * fade));
                }
            }
        }
        NVGRenderer.additive(false);
    }
}