package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;

public class HurtVignette extends Module {
    private final ColorSetting color = add(new ColorSetting("Color", 0xFFFF2D4D));
    private final NumberSetting intensity = add(new NumberSetting("Intensity", 0.6, 0.1, 1.0, 0.05));
    private final NumberSetting lowHp = add(new NumberSetting("Low HP at", 8, 2, 20, 1));

    private final AnimationUtil.Smooth alpha = new AnimationUtil.Smooth(0f, 12f);

    public HurtVignette() {
        super("HurtVignette", "Червоне віньєтування при ударі та низькому HP", Category.HUD);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float hurt = Math.min(1f, mc.player.hurtTime / 10f);
        float hp = mc.player.getHealth();
        float thr = lowHp.getFloat();
        float low = hp <= thr ? 1f - hp / thr : 0f;
        float pulse = low > 0f ? 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 4.0) : 1f;

        float target = Math.max(hurt * 0.9f, low * 0.7f * pulse) * intensity.getFloat();
        float a = alpha.update(target) * (float) toggleAnimation.get();
        if (a < 0.01f) return;
        NVGRenderer.vignette(color.getValue() | 0xFF000000, 0.55f, a);
    }
}