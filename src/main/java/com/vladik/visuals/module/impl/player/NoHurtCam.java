package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;

public class NoHurtCam extends Module {
    private Double saved;

    public NoHurtCam() {
        super("NoHurtCam", "Прибирає тряску камери при ударі", Category.PLAYER);
    }

    @Override
    protected void onEnable() {
        saved = mc.options.getDamageTiltStrength().getValue();
        apply();
    }

    @Override
    public void onTick() {
        apply();
    }

    @Override
    protected void onDisable() {
        if (saved != null) {
            mc.options.getDamageTiltStrength().setValue(saved);
            saved = null;
        }
    }

    private void apply() {
        var o = mc.options.getDamageTiltStrength();
        if (o.getValue() != 0.0) o.setValue(0.0);
    }
}