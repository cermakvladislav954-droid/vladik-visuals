package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;

public class AutoSprint extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Legit", "Legit", "KeepSprint"));
    private final BooleanSetting onlyForward = add(new BooleanSetting("Only Forward", true));
    private final BooleanSetting stopInWater = add(new BooleanSetting("Stop In Water", true));
    private final BooleanSetting stopWhenHungry = add(new BooleanSetting("Stop When Hungry", true));

    public AutoSprint() {
        super("AutoSprint", "Automatically sprints while moving", Category.PLAYER);
    }

    @Override
    protected void onDisable() {
        if (mc.player != null && !mc.options.sprintKey.isPressed()) {
            mc.player.setSprinting(false);
        }
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (mc.player.isSneaking() || mc.player.isGliding() || mc.player.hasVehicle()) return;

        if (stopInWater.isEnabled() && (mc.player.isTouchingWater() || mc.player.isSubmergedInWater())) {
            return;
        }

        if (stopWhenHungry.isEnabled() && mc.player.getHungerManager().getFoodLevel() <= 6 && !mc.player.isCreative()) {
            return;
        }

        var pInput = mc.player.input.playerInput;

        boolean movingForward = pInput.forward() || mc.options.forwardKey.isPressed();
        boolean movingAny = pInput.forward()
                || pInput.backward()
                || pInput.left()
                || pInput.right()
                || mc.options.forwardKey.isPressed()
                || mc.options.backKey.isPressed()
                || mc.options.leftKey.isPressed()
                || mc.options.rightKey.isPressed();

        boolean canSprint = onlyForward.isEnabled() ? movingForward : movingAny;

        if (canSprint && !mc.player.horizontalCollision) {
            if ("KeepSprint".equalsIgnoreCase(mode.getValue())) {
                mc.player.setSprinting(true);
            } else {
                mc.options.sprintKey.setPressed(true);
                mc.player.setSprinting(true);
            }
        }
    }
}