package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.Draw3D;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

public class ItemEsp extends Module {
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final NumberSetting range = add(new NumberSetting("Range", 32, 5, 100, 1));
    private final BooleanSetting labels = add(new BooleanSetting("Labels", true));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final float[] a = new float[3];
    private double phase;

    public ItemEsp() {
        super("ItemESP", "Світні мітки на предметах на землі", Category.WORLD);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null || mc.world == null || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        phase += AnimationUtil.dt() * 1.5;
        float t = (float) phase;
        int acc = accent.getValue() | 0xFF000000;
        float partial = Projector.partial();

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof ItemEntity ie)) continue;
            float dist = mc.player.distanceTo(ie);
            if (dist > range.getValue()) continue;
            double x = ie.getLerpedPos(partial).x, y = ie.getLerpedPos(partial).y + 0.35, z = ie.getLerpedPos(partial).z;
            if (!Projector.project(x, y + 0.08 * Math.sin(t * 2), z, a)) continue;

            float al = master * (float) Math.max(0, Math.min(1, 1 - (dist - range.getValue() * 0.7) / (range.getValue() * 0.3)));
            float s = Math.max(5f * S, a[2] * 0.14f);
            NVGRenderer.alpha(al);

            NVGRenderer.additive(true);
            NVGRenderer.radialGlow(a[0], a[1], s * 2.6f, Render2DUtil.withAlpha(acc, 0.3f));
            float[] qx = new float[4], qy = new float[4];
            for (int i = 0; i < 4; i++) {
                double an = t + Math.PI / 4 + i * Math.PI / 2;
                qx[i] = a[0] + (float) Math.cos(an) * s;
                qy[i] = a[1] + (float) Math.sin(an) * s;
            }
            for (int i = 0; i < 4; i++) Draw3D.glowLine(qx[i], qy[i], qx[(i + 1) & 3], qy[(i + 1) & 3], 1.5f * S, acc, 1f);
            NVGRenderer.additive(false);

            if (labels.isEnabled()) {
                String txt = ie.getStack().getName().getString();
                if (ie.getStack().getCount() > 1) txt += " x" + ie.getStack().getCount();
                float fs = 12f * S, tw = NVGRenderer.textWidth(BOLD, fs, txt), ph = 18f * S;
                NVGRenderer.roundedRect(a[0] - tw / 2f - 7f * S, a[1] - s - ph - 6f * S, tw + 14f * S, ph, ph / 2f, Theme.bgBottom());
                NVGRenderer.textCentered(BOLD, fs, txt, a[0], a[1] - s - ph / 2f - 6f * S, 0xFFFFFFFF);
            }
        }
        NVGRenderer.alpha(1f);
    }
}