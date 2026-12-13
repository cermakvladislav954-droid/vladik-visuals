package com.vladik.visuals.gui;

import com.vladik.visuals.module.Module;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Коли відкритий чат, HUD-модулі можна перетягувати лівою кнопкою миші. */
public final class HudEditor {
    private static Module dragged;
    private static int lastX, lastY;
    private static boolean prevDown;

    private HudEditor() {}

    public static boolean isEditing() {
        return MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
    }

    public static void render(DrawContext ctx, List<Module> modules) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!isEditing()) {
            dragged = null;
            prevDown = false;
            return;
        }

        var window = mc.getWindow();
        long handle = window.getHandle();
        int fbW = window.getFramebufferWidth(), fbH = window.getFramebufferHeight();
        double[] cx = new double[1], cy = new double[1];
        GLFW.glfwGetCursorPos(handle, cx, cy);
        int mx = (int) (cx[0] * fbW / (double) window.getWidth());
        int my = (int) (cy[0] * fbH / (double) window.getHeight());
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (down && !prevDown) {
            dragged = null;
            for (int i = modules.size() - 1; i >= 0; i--) {
                Module m = modules.get(i);
                if (!m.isDraggable() || !m.isEnabled() || !m.hasBounds()) continue;
                if (mx >= m.getBoundsX() && mx < m.getBoundsX() + m.getBoundsW()
                        && my >= m.getBoundsY() && my < m.getBoundsY() + m.getBoundsH()) {
                    dragged = m;
                    break;
                }
            }
        }
        if (!down) dragged = null;

        if (dragged != null) {
            int nx = Math.max(0, Math.min(fbW - dragged.getBoundsW(), dragged.getBoundsX() + (mx - lastX)));
            int ny = Math.max(0, Math.min(fbH - dragged.getBoundsH(), dragged.getBoundsY() + (my - lastY)));
            dragged.hudOffX += nx - dragged.getBoundsX();
            dragged.hudOffY += ny - dragged.getBoundsY();
        }
        lastX = mx;
        lastY = my;
        prevDown = down;

        // рамки навколо елементів, які можна рухати
        Render2DUtil.beginPixels(ctx);
        for (Module m : modules) {
            if (!m.isDraggable() || !m.isEnabled() || !m.hasBounds()) continue;
            boolean active = m == dragged;
            int col = active ? Theme.accent2() : 0x77FFFFFF;
            int x = m.getBoundsX(), y = m.getBoundsY(), w = m.getBoundsW(), h = m.getBoundsH();
            Render2DUtil.rect(ctx, x - 2, y - 2, w + 4, 2, col);
            Render2DUtil.rect(ctx, x - 2, y + h, w + 4, 2, col);
            Render2DUtil.rect(ctx, x - 2, y, 2, h, col);
            Render2DUtil.rect(ctx, x + w, y, 2, h, col);
            Render2DUtil.textS(ctx, m.getName(), x, y - 16, active ? Theme.accent2() : 0xCCFFFFFF, 1.1f);
        }
        String hint = "Перетягуй HUD лівою кнопкою миші";
        Render2DUtil.textS(ctx, hint, (Render2DUtil.screenW() - Render2DUtil.textWidthS(hint, 1.2f)) / 2f,
                Render2DUtil.screenH() - 120, 0xAAFFFFFF, 1.2f);
        Render2DUtil.endPixels(ctx);
    }
}