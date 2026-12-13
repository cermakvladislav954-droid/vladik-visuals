package com.vladik.visuals.gui;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.config.ConfigManager;
import com.vladik.visuals.module.ModuleManager;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfileScreen extends Screen {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final ModuleManager manager;
    private final AnimationUtil.Smooth open = new AnimationUtil.Smooth(0f, 12f);
    private final AnimationUtil.Smooth scrollAnim = new AnimationUtil.Smooth(0f, 18f);
    private final Map<String, AnimationUtil.Smooth> anims = new HashMap<>();
    private final TextInput input = new TextInput();
    private boolean wantSave = false;

    private boolean prevLeft, prevRS, left, leftClick, fieldHit, goBack;
    private int mx, my;
    private float S = 1f, a = 0f, scrollTarget, listContent, listVisible;
    private float clipTop = -1e9f, clipBottom = 1e9f;

    private String cfgText;
    private List<String> cfgs;
    private String status = "";
    private boolean statusOk = true;
    private long statusAt;

    public ProfileScreen(ModuleManager manager) {
        super(Text.literal("Configs"));
        this.manager = manager;
        this.cfgText = ConfigManager.active;
        this.cfgs = ConfigManager.list();
        long h = MinecraftClient.getInstance().getWindow().getHandle();
        this.prevRS = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return !input.isFocused(); }

    @Override
    public void close() {
        manager.suppressOpen();
        super.close();
    }

    @Override
    public void removed() {
        input.unhook();
        super.removed();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollTarget -= (float) vertical * 60f * S;
        return true;
    }

    private float anim(String key, float target) {
        return anims.computeIfAbsent(key, k -> new AnimationUtil.Smooth(target, 16f)).update(target);
    }

    private boolean in(float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean button(String id, String label, float x, float y, float w, float h, boolean primary) {
        boolean hov = in(x, y, w, h) && my >= clipTop && my <= clipBottom;
        Ui.pill(x, y, w, h, label, primary, anim(id, hov ? 1f : 0f), S);
        return hov && leftClick;
    }

    private void setStatus(String s, boolean ok) {
        status = s;
        statusOk = ok;
        statusAt = System.currentTimeMillis();
    }

    private void card(float x, float y, float w, float h) {
        NVGRenderer.roundedRect(x, y, w, h, 20f * S, 0x14FFFFFF);
        NVGRenderer.roundedOutline(x, y, w, h, 20f * S, Math.max(1f, S), 0x1AFFFFFF);
    }

    // ---------- дії конфігів ----------

private void doSave() {
    String raw = input.isFocused("cfg") ? input.text() : cfgText;
    String name = ConfigManager.sanitize(raw);
    if (name.isEmpty()) {
        setStatus("Введи назву конфігу", false);
        return;
    }
    if (ConfigManager.save(name, manager)) {
        ConfigManager.active = name;
        ConfigManager.manualSaveMode = false; // вимкнути режим ручного збереження після ручного сейву
        ConfigManager.saveState();
        cfgText = name;
        if (input.isFocused("cfg")) input.blur();
        cfgs = ConfigManager.list();
        setStatus("Збережено: " + name, true);
    } else {
        setStatus("Помилка збереження", false);
    }
}

private void loadConfig(String name) {
        if (ConfigManager.load(name, manager)) {
            cfgText = name;
            ConfigManager.manualSaveMode = true; // увімкнути режим ручного збереження після завантаження
            setStatus("Завантажено: " + name, true);
        } else {
            setStatus("Не вдалося завантажити " + name, false);
        }
    }

    private void deleteConfig(String name) {
        ConfigManager.delete(name);
        if (name.equals(ConfigManager.active)) {
            ConfigManager.active = "";
            ConfigManager.saveState();
        }
        cfgs = ConfigManager.list();
        setStatus("Видалено: " + name, true);
    }

    @Override
    public void render(DrawContext ctx, int guiMouseX, int guiMouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var window = mc.getWindow();
        long handle = window.getHandle();
        input.hook(handle);

        left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        leftClick = left && !prevLeft;
        prevLeft = left;

        boolean rs = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (rs && !prevRS && !input.isFocused()) {
            close();
            return;
        }
        prevRS = rs;

        TextInput.Event ev = input.update();
        if (input.isFocused()) {
            String id = input.focusId();
            if (ev == TextInput.Event.CHANGED || ev == TextInput.Event.ENTER) {
                cfgText = input.text();
            }
            if (ev == TextInput.Event.ENTER) {
                input.blur();
                doSave();
            } else if (ev == TextInput.Event.ESCAPE) {
                input.blur();
            }
        }

        double[] cx = new double[1], cy = new double[1];
        GLFW.glfwGetCursorPos(handle, cx, cy);
        mx = (int) (cx[0] * window.getFramebufferWidth() / (double) window.getWidth());
        my = (int) (cy[0] * window.getFramebufferHeight() / (double) window.getHeight());

        S = NVGRenderer.scale();
        a = open.update(1f);
        NVGRenderer.frame(this::draw);

        if (goBack) {
            goBack = false;
            mc.setScreen(new ClickGuiScreen(manager));
        }
    }

    private void draw() {
        fieldHit = false;
        listContent = 0f;
        int sw = NVGRenderer.screenW(), sh = NVGRenderer.screenH();
        float pw = Math.min(880f * S, sw - 40f), ph = Math.min(560f * S, sh - 40f);
        float px = (sw - pw) / 2f, py = (sh - ph) / 2f + (1f - a) * 26f * S;
        float pad = 26f * S, headH = 74f * S, rad = 26f * S, line = Math.max(1f, S);

        NVGRenderer.alpha(1f);
        NVGRenderer.roundedRect(0f, 0f, sw, sh, 0f, Render2DUtil.withAlpha(0xFF04030A, 0.42f * a));
        NVGRenderer.alpha(a);
        NVGRenderer.glass(px, py, pw, ph, rad, S);

        float tileY = py + 20f * S;
        NVGRenderer.roundedGradientDiag(px + pad, tileY, 36f * S, 36f * S, 12f * S, Theme.accent(), Theme.accent2());
        NVGRenderer.textCentered(BOLD, 20f * S, "V", px + pad + 18f * S, tileY + 18f * S, 0xFFFFFFFF);
        NVGRenderer.text(BOLD, 19f * S, "Vladik Visuals", px + pad + 48f * S, tileY + 18f * S, Theme.TEXT);
        float tw = NVGRenderer.textWidth(BOLD, 19f * S, "Vladik Visuals");
        NVGRenderer.text(REG, 17f * S, "/  Profile", px + pad + 48f * S + tw + 12f * S, tileY + 18f * S, Theme.TEXT_DIM);

        if (button("back", "Back", px + pw - pad - 92f * S, tileY, 92f * S, 36f * S, false)) goBack = true;
        NVGRenderer.roundedRect(px + pad, py + headH, pw - pad * 2f, line, 0f, 0x14FFFFFF);

        float top = py + headH + 18f * S, bottom = py + ph - 46f * S;
        float cardW = pw - pad * 2f, cardH = bottom - top;
        configsCard(px + pad, top, cardW, cardH);

        float maxScroll = Math.max(0f, listContent - listVisible);
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
        scrollAnim.update(scrollTarget);

        if (!status.isEmpty()) {
            float age = (System.currentTimeMillis() - statusAt) / 4500f;
            if (age < 1f) {
                NVGRenderer.textCentered(BOLD, 14f * S, status, px + pw / 2f, py + ph - 24f * S,
                        Render2DUtil.withAlpha(statusOk ? 0xFF4ADE80 : 0xFFF87171, 1f - age * age));
            }
        }
        if (leftClick && !fieldHit && input.isFocused()) input.blur();
        if (wantSave) {
            wantSave = false;
            doSave();
        }
        NVGRenderer.alpha(1f);
    }

    private void configsCard(float x, float y, float w, float h) {
        card(x, y, w, h);
        float ix = x + 22f * S, iw = w - 44f * S;
        NVGRenderer.text(BOLD, 19f * S, "Configs", ix, y + 30f * S, Theme.TEXT);
        String act = ConfigManager.active.isEmpty() ? "none" : ConfigManager.active;
        NVGRenderer.textRight(REG, 13f * S, "Active: " + act, x + w - 22f * S, y + 31f * S, Theme.TEXT_DIM);

        float fy = y + 56f * S, fh = 40f * S, bw = 84f * S, fw = iw - bw - 10f * S;
        boolean focused = input.isFocused("cfg");
        Ui.field(ix, fy, fw, fh, focused ? input.text() : cfgText, "config name", focused, S);
        if (leftClick && in(ix, fy, fw, fh)) {
            fieldHit = true;
            input.focus("cfg", cfgText, 24);
        }
        if (button("cfg:save", "Save", ix + fw + 10f * S, fy, bw, fh, true)) wantSave = true;

        float ly = fy + fh + 16f * S, lh = y + h - ly - 14f * S, rowH = 48f * S;
        listContent = Math.max(listContent, cfgs.size() * rowH);
        listVisible = lh;
        float scroll = scrollAnim.get();

        clipTop = ly;
        clipBottom = ly + lh;
        NVGRenderer.scissor(x, ly, w, lh);
        if (cfgs.isEmpty()) {
            NVGRenderer.text(REG, 14f * S, "No configs yet", ix, ly + 20f * S, Theme.TEXT_DIM);
        }
        String doLoad = null, doDel = null;
        for (int i = 0; i < cfgs.size(); i++) {
            String n = cfgs.get(i);
            float ry = ly + i * rowH - scroll;
            if (ry + rowH < ly || ry > ly + lh) continue;
            boolean isActive = n.equals(ConfigManager.active);
            float rh = rowH - 8f * S, cy = ry + rh / 2f;

            NVGRenderer.roundedRect(ix, ry, iw, rh, 14f * S,
                    isActive ? Render2DUtil.withAlpha(Theme.accent(), 0.22f) : 0x12FFFFFF);
            if (isActive) {
                NVGRenderer.roundedOutline(ix, ry, iw, rh, 14f * S, Math.max(1f, S), Render2DUtil.withAlpha(Theme.accent2(), 0.6f));
            }
            NVGRenderer.text(BOLD, 15f * S, n, ix + 18f * S, cy, Theme.TEXT);

            float bh = 30f * S, by = cy - bh / 2f;
            float delX = ix + iw - 12f * S - 34f * S;
            if (button("cfg:del:" + n, "×", delX, by, 34f * S, bh, false)) doDel = n;
            if (button("cfg:load:" + n, isActive ? "Loaded" : "Load", delX - 8f * S - 78f * S, by, 78f * S, bh, !isActive)) doLoad = n;
        }
        NVGRenderer.resetScissor();
        clipTop = -1e9f;
        clipBottom = 1e9f;
        if (doLoad != null) loadConfig(doLoad);
        if (doDel != null) deleteConfig(doDel);
    }
}