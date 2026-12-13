package com.vladik.visuals.module;

public enum Category {
    HUD("HUD"),
    WORLD("World"),
    PLAYER("Player"),
    MISC("Misc");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}