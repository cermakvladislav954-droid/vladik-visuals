package com.vladik.visuals;

import com.vladik.visuals.module.impl.player.Zoom;

/**
 * Shared state for Zoom mixin - accessible from both mixin and module.
 * This avoids Mixin restrictions on static method visibility.
 */
public final class ZoomState {
    private ZoomState() {}

    public static Zoom zoomInstance;
    public static double currentFovMul = 1.0;
    public static float currentBarsPercent = 0f;
}