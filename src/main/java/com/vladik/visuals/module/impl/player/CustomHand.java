package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;

public class CustomHand extends Module {
    // Права рука
    public final NumberSetting rightX = add(new NumberSetting("Right X", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting rightY = add(new NumberSetting("Right Y", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting rightZ = add(new NumberSetting("Right Z", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting rightScale = add(new NumberSetting("Right Scale", 1.0, 0.2, 2.5, 0.05));

    // Ліва рука
    public final NumberSetting leftX = add(new NumberSetting("Left X", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting leftY = add(new NumberSetting("Left Y", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting leftZ = add(new NumberSetting("Left Z", 0.0, -50.0, 50.0, 1.0));
    public final NumberSetting leftScale = add(new NumberSetting("Left Scale", 1.0, 0.2, 2.5, 0.05));

    // Поворот предмета
    public final NumberSetting rotPitch = add(new NumberSetting("Pitch", 0.0, -90.0, 90.0, 1.0));
    public final NumberSetting rotYaw = add(new NumberSetting("Yaw", 0.0, -90.0, 90.0, 1.0));
    public final NumberSetting rotRoll = add(new NumberSetting("Roll", 0.0, -90.0, 90.0, 1.0));

    // Анімація замаху (як у Swing Animation Plus)
    public final ModeSetting swingMode = add(new ModeSetting("Swing Mode", "Mode 1", "Mode 1", "Mode 2", "Mode 3", "Mode 4", "Mode 5"));
    public final NumberSetting swingStrength = add(new NumberSetting("Swing Strength", 45.0, 20.0, 75.0, 1.0));
    public final BooleanSetting customSwing = add(new BooleanSetting("Custom Swing", true));
    public final BooleanSetting noSwing = add(new BooleanSetting("No Swing", false));

    public CustomHand() {
        super("CustomHand", "ViewModel position, scale, rotation and swing animations", Category.PLAYER);
    }
}