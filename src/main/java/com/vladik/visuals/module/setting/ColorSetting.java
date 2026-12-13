package com.vladik.visuals.module.setting;

public class ColorSetting extends Setting<Integer> {
    /** Колір у форматі ARGB (0xAARRGGBB). */
    public ColorSetting(String name, int argb) {
        super(name, argb);
    }

    public int getRed()   { return (value >> 16) & 0xFF; }
    public int getGreen() { return (value >> 8) & 0xFF; }
    public int getBlue()  { return value & 0xFF; }
    public int getAlpha() { return (value >> 24) & 0xFF; }

    public void setRgb(int r, int g, int b) {
        value = (getAlpha() << 24) | (r << 16) | (g << 8) | b;
    }
}