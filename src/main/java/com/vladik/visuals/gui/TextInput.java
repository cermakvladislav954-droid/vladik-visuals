package com.vladik.visuals.gui;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;

import java.util.concurrent.ConcurrentLinkedQueue;

/** Ввід тексту для екранів: працює поверх GLFW, не залежить від методів Screen. */
public final class TextInput {
    public enum Event { NONE, CHANGED, ENTER, ESCAPE }

    private final ConcurrentLinkedQueue<Integer> queue = new ConcurrentLinkedQueue<>();
    private final StringBuilder buf = new StringBuilder();

    private GLFWCharCallback mine, prev;
    private long handle;
    private boolean hooked;

    private String focusId;
    private int max = 24;
    private boolean prevBack, prevEnter, prevEsc;
    private long backSince, backLast;

    public void hook(long window) {
        if (hooked) return;
        handle = window;
        mine = GLFWCharCallback.create((w, codepoint) -> {
            queue.add(codepoint);
            if (prev != null) prev.invoke(w, codepoint);
        });
        prev = GLFW.glfwSetCharCallback(window, mine);
        hooked = true;
    }

    public void unhook() {
        if (!hooked) return;
        GLFW.glfwSetCharCallback(handle, prev);
        if (mine != null) mine.free();
        mine = null;
        hooked = false;
        focusId = null;
        queue.clear();
    }

    public boolean isFocused() { return focusId != null; }
    public boolean isFocused(String id) { return id.equals(focusId); }
    public String focusId() { return focusId; }
    public String text() { return buf.toString(); }

    public void focus(String id, String initial, int maxLength) {
        focusId = id;
        buf.setLength(0);
        if (initial != null) buf.append(initial);
        max = maxLength;
        queue.clear();
    }

    public void blur() {
        focusId = null;
        queue.clear();
    }

    private boolean deleteLast() {
        if (buf.length() == 0) return false;
        buf.setLength(buf.length() - 1);
        return true;
    }

    /** Викликати щокадру. Повертає подію, якщо вона була. */
    public Event update() {
        boolean back = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_BACKSPACE) == GLFW.GLFW_PRESS;
        boolean enter = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_KP_ENTER) == GLFW.GLFW_PRESS;
        boolean esc = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_ESCAPE) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();

        Event ev = Event.NONE;
        if (focusId != null) {
            boolean changed = false;
            Integer cp;
            while ((cp = queue.poll()) != null) {
                if (cp >= 32 && cp != 127 && buf.length() < max) {
                    buf.appendCodePoint(cp);
                    changed = true;
                }
            }
            if (back) {
                if (!prevBack) {
                    backSince = now;
                    backLast = now;
                    changed |= deleteLast();
                } else if (now - backSince > 420 && now - backLast > 35) {
                    backLast = now;
                    changed |= deleteLast();
                }
            }
            if (changed) ev = Event.CHANGED;
            if (enter && !prevEnter) ev = Event.ENTER;
            if (esc && !prevEsc) ev = Event.ESCAPE;
        } else {
            queue.clear();
        }
        prevBack = back;
        prevEnter = enter;
        prevEsc = esc;
        return ev;
    }
}