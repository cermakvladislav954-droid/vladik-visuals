package com.vladik.visuals.module.setting;

public class ModeSetting extends Setting<String> {
    private final String[] modes;
    private int index;

    public ModeSetting(String name, String defaultMode, String... modes) {
        super(name, defaultMode);
        this.modes = modes;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(defaultMode)) index = i;
        }
    }

    public String[] getModes() { return modes; }

    public void cycle() {
        index = (index + 1) % modes.length;
        value = modes[index];
    }

    public boolean is(String mode) { return value.equals(mode); }

    public void setMode(String mode) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(mode)) {
                index = i;
                value = mode;
                return;
            }
        }
    }

}