package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.NumberSetting;

public class LowFire extends Module {
    /** Читається з Mixin. */
    public static volatile boolean active;
    public static volatile float offset = 0.45f;

    private final NumberSetting lower = add(new NumberSetting("Lower by", 0.45, 0.0, 1.0, 0.05));

    public LowFire() {
        super("LowFire", "Опускає вогонь на екрані, щоб не заважав бачити", Category.PLAYER);
    }

    @Override
    protected void onEnable() { active = true; offset = lower.getFloat(); }

    @Override
    protected void onDisable() { active = false; }

    @Override
    public void onTick() { offset = lower.getFloat(); }
}