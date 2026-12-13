package com.vladik.visuals.module.setting;

import org.lwjgl.glfw.GLFW;

public class KeyBindSetting extends Setting<Integer> {
    private final boolean allowNone;

    public KeyBindSetting(String name, int defaultKey) {
        this(name, defaultKey, true);
    }

    public KeyBindSetting(String name, int defaultKey, boolean allowNone) {
        super(name, defaultKey);
        this.allowNone = allowNone;
    }

    @Override
    public Integer getValue() {
        return value;
    }

    @Override
    public void setValue(Integer value) {
        this.value = value;
    }

    public void setKey(int key) {
        this.value = key;
    }

    public int getKey() {
        return value;
    }

    public boolean isUnbound() {
        return value == GLFW.GLFW_KEY_UNKNOWN;
    }

    public String getDisplayName() {
        if (isUnbound()) return "None";
        return com.vladik.visuals.util.KeyNames.of(value);
    }
}