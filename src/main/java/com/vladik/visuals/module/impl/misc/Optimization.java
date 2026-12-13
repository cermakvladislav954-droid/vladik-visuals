package com.vladik.visuals.module.impl.misc;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;

public class Optimization extends Module {
    public static Optimization INSTANCE;

    // Particles
    public final BooleanSetting disableParticles = add(new BooleanSetting("Disable Particles", false));
    public final ModeSetting particleLevel = add(new ModeSetting("Particle Level", "All", "All", "Reduced", "Minimal", "None"));

    // Weather & Sky
    public final BooleanSetting disableRain = add(new BooleanSetting("Disable Rain/Snow", false));
    public final BooleanSetting disableClouds = add(new BooleanSetting("Disable Clouds", false));
    public final BooleanSetting disableVoidFog = add(new BooleanSetting("Disable Void Fog", true));

    // Lighting & Graphics
    public final BooleanSetting fastVisuals = add(new BooleanSetting("Fast Visuals", true));
    public final BooleanSetting disableFancyGraphics = add(new BooleanSetting("Disable Fancy Graphics", true));

    // Performance
    public final BooleanSetting fastMath = add(new BooleanSetting("Fast Math", true));
    public final NumberSetting maxParticles = add(new NumberSetting("Max Particles", 4000, 0, 10000, 500));
    public final NumberSetting blockEntityRenderDistance = add(new NumberSetting("Block Entity Render Dist", 64, 16, 128, 16));

    public Optimization() {
        super("Optimization", "Оптимізація для підвищення FPS", Category.MISC);
        INSTANCE = this;
    }

    public static boolean isFastVisualsActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.fastVisuals.isEnabled();
    }

    public static boolean isDisableParticlesActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.disableParticles.isEnabled();
    }

    public static boolean isDisableRainActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.disableRain.isEnabled();
    }

    public static boolean isDisableCloudsActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.disableClouds.isEnabled();
    }

    public static boolean isDisableVoidFogActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.disableVoidFog.isEnabled();
    }

    public static boolean isDisableFancyGraphicsActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.disableFancyGraphics.isEnabled();
    }

    public static boolean isFastMathActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.fastMath.isEnabled();
    }

    public static int getMaxParticles() {
        if (INSTANCE == null || !INSTANCE.isEnabled()) return Integer.MAX_VALUE;
        if (INSTANCE.disableParticles.isEnabled()) return 0;
        String level = INSTANCE.particleLevel.getValue();
        if (level.equals("None")) return 0;
        if (level.equals("Minimal")) return 100;
        if (level.equals("Reduced")) return INSTANCE.maxParticles.getInt();
        return Integer.MAX_VALUE; // All
    }

    public static int getBlockEntityRenderDistance() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE.blockEntityRenderDistance.getInt() : 64;
    }
}