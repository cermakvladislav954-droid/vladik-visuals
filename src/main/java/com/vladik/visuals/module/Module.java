package com.vladik.visuals.module;


import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.config.ConfigManager;
import com.vladik.visuals.module.setting.Setting;
import com.vladik.visuals.VladikVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;
import com.vladik.visuals.module.impl.hud.NotificationsModule;
import com.vladik.visuals.notification.NotificationManager;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private int key = GLFW.GLFW_KEY_UNKNOWN;

    /** 0..1, плавний стан ввімкнення (для ArrayList, GUI тощо). */
    public final Animation toggleAnimation = new Animation(Easing.EASE_OUT_CUBIC, 250);

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    // ---- життєвий цикл ----
    protected void onEnable() {}
    protected void onDisable() {}
    /** Викликається щотіка, якщо модуль увімкнений. */
    public void onTick() {}

    /**
     * Що відбувається при натисканні бінду.
     * За замовчуванням вмикає/вимикає модуль.
     * Модулі-дії (ElytraSwap, OffhandSwap) перевизначать цей метод.
     */
    public void onKeyPress() {
        toggle();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        toggleAnimation.run(enabled ? 1.0 : 0.0);
        if (enabled) onEnable(); else onDisable();
        // сповіщення лише у світі, і не про сам модуль Notifications
        if (mc.player != null && !(this instanceof NotificationsModule)) {
            NotificationManager.moduleToggled(this, enabled);
        }
        // автозбереження конфігу при зміні стану модуля
        if (mc.world != null && VladikVisuals.getInstance() != null) {
            ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
        }
    }

    /**
     * Малювання на HUD. Викликається щокадру, поки модуль увімкнений
     * і ще кілька мілісекунд після вимкнення (для плавного зникання).
     * Прозорість множ на toggleAnimation.get().
     */
    public void onRender2D(DrawContext context) {}

    // ---- налаштування ----
    protected <T extends Setting<?>> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting<?>> getSettings() { return Collections.unmodifiableList(settings); }

    // ---- геттери ----
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }

    // ---- позиція HUD (перетягування мишкою в чаті) ----
    public int hudOffX, hudOffY;
    private int boundsX, boundsY, boundsW, boundsH;
    private boolean draggable;

    protected void setDraggable(boolean draggable) { this.draggable = draggable; }
    public boolean isDraggable() { return draggable; }

    /** Модуль викликає це щокадру з реальною областю, яку він займає (у пікселях екрана). */
    protected void setBounds(int x, int y, int w, int h) {
        boundsX = x; boundsY = y; boundsW = w; boundsH = h;
    }

    public boolean hasBounds() { return boundsW > 0 && boundsH > 0; }
    public int getBoundsX() { return boundsX; }
    public int getBoundsY() { return boundsY; }
    public int getBoundsW() { return boundsW; }
    public int getBoundsH() { return boundsH; }

    /** true, якщо модуль малюється через NanoVG (метод onRenderNVG). */
    public boolean usesNVG() { return false; }

    /** Малювання через NanoVG. Координати в реальних пікселях екрана. */
    public void onRenderNVG() {}

    /** Встановлює стан без сповіщень і анімації (для завантаження конфігу). */
    public void loadState(boolean en) {
        toggleAnimation.set(en ? 1.0 : 0.0);
        boolean changed = this.enabled != en;
        this.enabled = en;
        if (changed) {
            if (en) onEnable(); else onDisable();
        }
    }


}