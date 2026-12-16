package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.KeyBindSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.ZoomState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWScrollCallback;

public class Zoom extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Hold", "Hold", "Toggle"));
    private final NumberSetting zoomLevel = add(new NumberSetting("Zoom Level", 3.0, 1.0, 10.0, 0.5));
    private final NumberSetting minZoom = add(new NumberSetting("Min Zoom", 1.0, 1.0, 10.0, 0.5));
    private final NumberSetting maxZoom = add(new NumberSetting("Max Zoom", 10.0, 1.0, 20.0, 0.5));
    private final NumberSetting wheelStep = add(new NumberSetting("Wheel Step", 0.5, 0.1, 2.0, 0.1));
    private final BooleanSetting smoothZoom = add(new BooleanSetting("Smooth Zoom", true));
    private final NumberSetting smoothTime = add(new NumberSetting("Smooth Time (ms)", 240, 0, 1000, 10));
    private final ModeSetting easing = add(new ModeSetting("Easing", "Ease Out Cubic",
            "Linear",
            "Ease In Cubic", "Ease In Quart", "Ease In Quint", "Ease In Sine", "Ease In Expo", "Ease In Circ", "Ease In Back", "Ease In Elastic", "Ease In Bounce",
            "Ease Out Cubic", "Ease Out Quart", "Ease Out Quint", "Ease Out Sine", "Ease Out Expo", "Ease Out Circ", "Ease Out Back", "Ease Out Elastic", "Ease Out Bounce",
            "Ease In Out Cubic", "Ease In Out Quart", "Ease In Out Quint", "Ease In Out Sine", "Ease In Out Expo", "Ease In Out Circ", "Ease In Out Back", "Ease In Out Elastic", "Ease In Out Bounce"
    ));
    private final BooleanSetting cinematicBars = add(new BooleanSetting("Cinematic Bars", true));
    private final NumberSetting barsPercent = add(new NumberSetting("Bars %", 15.0, 0.0, 50.0, 1.0));
    private final BooleanSetting hideHud = add(new BooleanSetting("Hide HUD", true));
    private final BooleanSetting mouseWheel = add(new BooleanSetting("Mouse Wheel", true));
    private final KeyBindSetting zoomKeybind = add(new KeyBindSetting("Zoom Key", GLFW.GLFW_KEY_UNKNOWN, true));

    // Animation for smooth FOV multiplier interpolation
    private Animation fovAnim = new Animation(Easing.EASE_OUT_CUBIC, 240);
    // Animation for cinematic bars
    private Animation barsAnim = new Animation(Easing.EASE_OUT_CUBIC, 240);

    private Easing getCurrentEasing() {
        return switch (easing.getValue()) {
            case "Linear" -> Easing.LINEAR;
            case "Ease In Cubic" -> Easing.EASE_IN_CUBIC;
            case "Ease In Quart" -> Easing.EASE_IN_QUART;
            case "Ease In Quint" -> Easing.EASE_IN_QUINT;
            case "Ease In Sine" -> Easing.EASE_IN_SINE;
            case "Ease In Expo" -> Easing.EASE_IN_EXPO;
            case "Ease In Circ" -> Easing.EASE_IN_CIRC;
            case "Ease In Back" -> Easing.EASE_IN_BACK;
            case "Ease In Elastic" -> Easing.EASE_IN_ELASTIC;
            case "Ease In Bounce" -> Easing.EASE_IN_BOUNCE;
            case "Ease Out Cubic" -> Easing.EASE_OUT_CUBIC;
            case "Ease Out Quart" -> Easing.EASE_OUT_QUART;
            case "Ease Out Quint" -> Easing.EASE_OUT_QUINT;
            case "Ease Out Sine" -> Easing.EASE_OUT_SINE;
            case "Ease Out Expo" -> Easing.EASE_OUT_EXPO;
            case "Ease Out Circ" -> Easing.EASE_OUT_CIRC;
            case "Ease Out Back" -> Easing.EASE_OUT_BACK;
            case "Ease Out Elastic" -> Easing.EASE_OUT_ELASTIC;
            case "Ease Out Bounce" -> Easing.EASE_OUT_BOUNCE;
            case "Ease In Out Cubic" -> Easing.EASE_IN_OUT_CUBIC;
            case "Ease In Out Quart" -> Easing.EASE_IN_OUT_QUART;
            case "Ease In Out Quint" -> Easing.EASE_IN_OUT_QUINT;
            case "Ease In Out Sine" -> Easing.EASE_IN_OUT_SINE;
            case "Ease In Out Expo" -> Easing.EASE_IN_OUT_EXPO;
            case "Ease In Out Circ" -> Easing.EASE_IN_OUT_CIRC;
            case "Ease In Out Back" -> Easing.EASE_IN_OUT_BACK;
            case "Ease In Out Elastic" -> Easing.EASE_IN_OUT_ELASTIC;
            case "Ease In Out Bounce" -> Easing.EASE_IN_OUT_BOUNCE;
            default -> Easing.EASE_OUT_CUBIC;
        };
    }

    private double currentFovMul = 1.0;
    private double targetFovMul = 1.0;
    private double heldFovMul = 1.0;
    private boolean wasZooming = false;
    private boolean wasKeyPressed = false; // Track previous key press state for toggle mode
    private boolean wasScrollCallbackRegistered = false;
    private boolean hudWasHidden = false;
    private boolean wasInGui = false;
    private boolean wasZoomingState = false; // Track previous isZooming state
    private double scrollAccumulator = 0.0;
    private GLFWScrollCallback scrollCallback;
    private GLFWScrollCallback previousScrollCallback; // Minecraft's original callback

    public Zoom() {
        super("Zoom", "Zoom in with a keybind. Scroll to adjust zoom level.", Category.PLAYER);
        // Default key is unbound (set in KeyBindSetting)
    }

    @Override
    protected void onEnable() {
        currentFovMul = 1.0;
        targetFovMul = 1.0;
        heldFovMul = zoomLevel.getValue();
        wasZooming = false;
        wasKeyPressed = false;
        wasScrollCallbackRegistered = false;
        hudWasHidden = false;
        wasInGui = false;
        wasZoomingState = false;
        scrollAccumulator = 0.0;
        previousScrollCallback = null;
        Easing currentEasing = getCurrentEasing();
        fovAnim = new Animation(currentEasing, smoothTime.getInt());
        fovAnim.set(1.0);
        barsAnim = new Animation(currentEasing, smoothTime.getInt());
        barsAnim.set(0.0);
        ZoomState.zoomInstance = this;
    }

    @Override
    protected void onDisable() {
        restoreState();
        ZoomState.zoomInstance = null;
        unregisterScrollCallback();
    }

    private void recreateAnimations() {
        long duration = smoothTime.getInt();
        double fovVal = fovAnim.get();
        double barsVal = barsAnim.get();
        Easing currentEasing = getCurrentEasing();
        fovAnim = new Animation(currentEasing, duration, fovVal);
        barsAnim = new Animation(currentEasing, duration, barsVal);
    }

    private void registerScrollCallback() {
        if (wasScrollCallbackRegistered || !mouseWheel.isEnabled() || mc.getWindow() == null) return;
        // Don't register if a GUI is open - let Minecraft handle scroll normally
        if (mc.currentScreen != null) return;
        long window = mc.getWindow().getHandle();
        // Save Minecraft's current callback (if any) so we can chain to it
        previousScrollCallback = GLFW.glfwSetScrollCallback(window, null);
        scrollCallback = GLFWScrollCallback.create((w, xOffset, yOffset) -> {
            if (mc.currentScreen == null && mc.player != null) {
                scrollAccumulator += yOffset;
            }
            // Chain to Minecraft's original callback
            if (previousScrollCallback != null) {
                previousScrollCallback.invoke(w, xOffset, yOffset);
            }
        });
        GLFW.glfwSetScrollCallback(window, scrollCallback);
        wasScrollCallbackRegistered = true;
    }

    private void unregisterScrollCallback() {
        if (!wasScrollCallbackRegistered || scrollCallback == null || mc.getWindow() == null) return;
        long window = mc.getWindow().getHandle();
        // Restore Minecraft's original callback instead of setting to null
        GLFW.glfwSetScrollCallback(window, previousScrollCallback);
        scrollCallback.free();
        scrollCallback = null;
        previousScrollCallback = null;
        wasScrollCallbackRegistered = false;
    }

    private void updateScrollCallbackState(boolean isZooming) {
        boolean inGui = mc.currentScreen != null;

        // Handle GUI open/close
        if (inGui != wasInGui) {
            wasInGui = inGui;
            if (inGui) {
                // GUI opened - unregister to let Minecraft handle scroll
                unregisterScrollCallback();
            } else if (mouseWheel.isEnabled() && isZooming) {
                // GUI closed - re-register if currently zooming
                registerScrollCallback();
            }
        }

        // Handle zoom state changes (only when not in GUI)
        if (!inGui && mouseWheel.isEnabled()) {
            if (isZooming && !wasZoomingState) {
                // Zoom started - register callback
                registerScrollCallback();
            } else if (!isZooming && wasZoomingState) {
                // Zoom ended - unregister callback
                unregisterScrollCallback();
            }
        }
        wasZoomingState = isZooming;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.options == null) return;

        // Recreate animations if smooth time or easing changed
        if (fovAnim.getDurationMs() != smoothTime.getInt() || fovAnim.getEasing() != getCurrentEasing()) {
            recreateAnimations();
        }

        long window = mc.getWindow().getHandle();
        int key = zoomKeybind.getKey();
        boolean keyPressed = key != GLFW.GLFW_KEY_UNKNOWN && GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;

        boolean isZooming;
        if (mode.is("Toggle")) {
            // Toggle on key press (rising edge detection)
            if (keyPressed && !wasKeyPressed) {
                isZooming = !wasZooming;
            } else {
                isZooming = wasZooming;
            }
            wasKeyPressed = keyPressed;
        } else {
            isZooming = keyPressed;
        }

        // Handle GUI state changes and zoom state changes for scroll callback
        updateScrollCallbackState(isZooming);

        // Handle mouse wheel zoom adjustment (only when zooming and not in GUI)
        if (mouseWheel.isEnabled() && isZooming && mc.currentScreen == null && scrollAccumulator != 0.0) {
            heldFovMul = clamp(heldFovMul - scrollAccumulator * wheelStep.getValue(), minZoom.getValue(), maxZoom.getValue());
            scrollAccumulator = 0.0;
        } else if (!isZooming || mc.currentScreen != null) {
            scrollAccumulator = 0.0;
        }

        if (isZooming) {
            targetFovMul = 1.0 / heldFovMul;
        } else {
            targetFovMul = 1.0;
        }

        // Animate FOV multiplier
        if (smoothZoom.isEnabled() && smoothTime.getInt() > 0) {
            fovAnim.run(targetFovMul);
            currentFovMul = fovAnim.get();
        } else {
            currentFovMul = targetFovMul;
            fovAnim.set(currentFovMul);
        }

        // Animate cinematic bars
        double targetBars = isZooming && cinematicBars.isEnabled() ? barsPercent.getValue() / 100.0 : 0.0;
        if (smoothZoom.isEnabled() && smoothTime.getInt() > 0) {
            barsAnim.run(targetBars);
        } else {
            barsAnim.set(targetBars);
        }

        // Handle HUD hiding
        if (hideHud.isEnabled()) {
            if (isZooming && !hudWasHidden && !mc.options.hudHidden) {
                mc.options.hudHidden = true;
                hudWasHidden = true;
            } else if (!isZooming && hudWasHidden && mc.options.hudHidden) {
                mc.options.hudHidden = false;
                hudWasHidden = false;
            }
        }

        // Update the mixin state with current values
        ZoomState.currentFovMul = currentFovMul;
        ZoomState.currentBarsPercent = (float) barsAnim.get();
    }

    private void restoreState() {
        targetFovMul = 1.0;
        currentFovMul = 1.0;
        fovAnim.set(1.0);
        barsAnim.set(0.0);
        ZoomState.currentFovMul = 1.0;
        ZoomState.currentBarsPercent = 0f;

        if (hudWasHidden && mc.options != null && mc.options.hudHidden) {
            mc.options.hudHidden = false;
            hudWasHidden = false;
        }
    }

    @Override
    public void onRender2D(DrawContext context)  {
        float barsPercent = ZoomState.currentBarsPercent;
        if (barsPercent > 0.001f && mc.getWindow() != null) {
            int width = mc.getWindow().getScaledWidth();
            int height = mc.getWindow().getScaledHeight();
            int barHeight = (int) (height * barsPercent);

            // Draw black bars at top and bottom
            context.fill(0, 0, width, barHeight, 0xFF000000);
            context.fill(0, height - barHeight, width, height, 0xFF000000);
        }
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    // Getters for mixin
    public double getCurrentFovMul() {
        return currentFovMul;
    }

    public float getCurrentBarsPercent() {
        return (float) barsAnim.get();
    }

    public boolean isZoomingActive() {
        return targetFovMul != 1.0 || Math.abs(currentFovMul - 1.0) > 1e-4;
    }
}