package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.render.NVGRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

public class Fullbright extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Gamma", "Gamma", "Night Vision", "Lightmap"));
    private final NumberSetting gamma = add(new NumberSetting("Gamma", 10.0, 0.5, 100.0, 0.5));
    private final BooleanSetting noFog = add(new BooleanSetting("No Fog", true));
    private final ColorSetting nightVisionColor = add(new ColorSetting("Night Vision Color", 0xFF00FFFF));

    private double prevGamma = -1;

    public Fullbright() {
        super("Fullbright", "See in the dark without torches", Category.PLAYER);
    }

    @Override
    protected void onEnable() {
        if (mode.is("Gamma")) {
            prevGamma = mc.options.getGamma().getValue();
            mc.options.getGamma().setValue(gamma.getValue());
        }
    }

    @Override
    protected void onDisable() {
        restore();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;

        switch (mode.getValue()) {
            case "Gamma" -> {
                if (mc.options.getGamma().getValue() != gamma.getValue()) {
                    mc.options.getGamma().setValue(gamma.getValue());
                }
            }
            case "Night Vision" -> {
                // Apply night vision effect
                mc.player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.NIGHT_VISION,
                    220, 0, false, false, true
                ));
            }
            case "Lightmap" -> {
                // Handled in render - just brightens visually
            }
        }
    }

    @Override
    public boolean usesNVG() { return mode.is("Lightmap"); }

    @Override
    public void onRenderNVG() {
        if (!mode.is("Lightmap") || mc.player == null || mc.world == null) return;

        // Draw a subtle fullbright overlay
        float a = (float) toggleAnimation.get();
        if (a < 0.01f) return;

        int color = nightVisionColor.getValue() & 0x00FFFFFF;
        int alpha = (int) (0.15f * a * 255);
        int fullColor = color | (alpha << 24);

        float w = NVGRenderer.screenW();
        float h = NVGRenderer.screenH();
        NVGRenderer.roundedRect(0, 0, w, h, 0, fullColor);
    }

    private void restore() {
        if (prevGamma >= 0) {
            mc.options.getGamma().setValue(prevGamma);
            prevGamma = -1;
        }
        // Remove night vision effect if we added it
        if (mode.is("Night Vision") && mc.player != null) {
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION);
        }
    }
}