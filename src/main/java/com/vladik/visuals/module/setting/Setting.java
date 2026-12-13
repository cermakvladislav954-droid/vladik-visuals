package com.vladik.visuals.module.setting;

import java.util.function.Supplier;

public abstract class Setting<T> {
    private final String name;
    protected T value;
    private Supplier<Boolean> visibility = () -> true;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.value = defaultValue;
    }

    public String getName() { return name; }
    public T getValue() { return value; }
    public void setValue(T value) { this.value = value; }

    /** Налаштування показується в GUI лише коли умова true. */
    public Setting<T> visibleWhen(Supplier<Boolean> condition) {
        this.visibility = condition;
        return this;
    }

    public boolean isVisible() { return visibility.get(); }
}