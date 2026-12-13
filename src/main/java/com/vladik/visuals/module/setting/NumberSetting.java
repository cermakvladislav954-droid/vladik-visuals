package com.vladik.visuals.module.setting;

public class NumberSetting extends Setting<Double> {
    private final double min, max, step;

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override
    public void setValue(Double newValue) {
        double v = Math.max(min, Math.min(max, newValue));
        if (step > 0) v = Math.round(v / step) * step;
        this.value = Math.max(min, Math.min(max, v));
    }

    public double getMin() { return min; }
    public double getMax() { return max; }
    public float getFloat() { return value.floatValue(); }
    public int getInt() { return value.intValue(); }
}