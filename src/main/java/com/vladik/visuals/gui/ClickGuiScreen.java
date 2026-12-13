package com.vladik.visuals.gui;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.config.ConfigManager;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.ModuleManager;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.KeyBindSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.module.setting.Setting;
import com.vladik.visuals.module.setting.StringSetting;
import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import com.vladik.visuals.util.KeyNames;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClickGuiScreen extends Screen {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final ModuleManager manager;
    private final AnimationUtil.Smooth open = new AnimationUtil.Smooth(0f, 12f);
    private final AnimationUtil.Smooth settingsAnim = new AnimationUtil.Smooth(0f, 14f);
    private final AnimationUtil.Smooth scrollAnim = new AnimationUtil.Smooth(0f, 18f);
    private final AnimationUtil.Smooth settingsScrollAnim = new AnimationUtil.Smooth(0f, 18f);
    private final AnimationUtil.Smooth tabX = new AnimationUtil.Smooth(0f, 18f);
    private final AnimationUtil.Smooth tabW = new AnimationUtil.Smooth(0f, 18f);
    private final Map<String, AnimationUtil.Smooth> anims = new HashMap<>();
    private final TextInput input = new TextInput();

    // Dropdown state for ModeSetting
    private ModeSetting openDropdown = null;
    private int dropdownSelection = -1;

    private final boolean[] prevKeys = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private boolean prevLeft, prevRight, left, leftClick, rightClick, tabInit;
    private boolean fieldHit, overDrawer;
    private int mx, my;
    private float S = 1f, a = 0f;
    private float clipTop = -1e9f, clipBottom = 1e9f;

    private Category current = Category.values()[0];
    private boolean showConfigs = false;
    private Module settingsModule, shown, lastShown, binding;
    private StringSetting focusedSetting;
    private KeyBindSetting bindingSetting;
    private Object dragging;
    private float scrollTarget, settingsScrollTarget;

    public ClickGuiScreen(ModuleManager manager) {
        super(Text.literal("ClickGUI"));
        this.manager = manager;
        prevKeys[GLFW.GLFW_KEY_RIGHT_SHIFT] = true;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return binding == null && !input.isFocused(); }

    @Override
    public void removed() {
        input.unhook();
        super.removed();
    }

    /** Вимикає ванільне розмиття та затемнення фону: наше скло має лишатися чітким. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (overDrawer) settingsScrollTarget -= (float) vertical * 50f * S;
        else scrollTarget -= (float) vertical * 70f * S;
        return true;
    }

    // ---------- допоміжне ----------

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

    private void drawSwitch(float x, float y, float t) {
        NVGRenderer.roundedRect(x, y, 50f * S, 28f * S, 14f * S, Render2DUtil.lerpColor(0x26FFFFFF, Theme.accent(), t));
        NVGRenderer.circle(x + 14f * S + t * 22f * S, y + 14f * S, 10.5f * S, 0xFFFFFFFF);
    }

    private static String fmt(double v) {
        return Math.abs(v - Math.round(v)) < 1e-9 ? String.valueOf(Math.round(v)) : String.format("%.2f", v);
    }

    // ---------- ввід + кадр ----------

    @Override
    public void render(DrawContext ctx, int guiMouseX, int guiMouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var window = mc.getWindow();
        long handle = window.getHandle();
        input.hook(handle);

        left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        leftClick = left && !prevLeft;
        rightClick = right && !prevRight;
        prevLeft = left;
        prevRight = right;
        if (!left) dragging = null;

        // Close dropdown on click outside
        if (leftClick && openDropdown != null) {
            // Will be handled in the dropdown rendering logic
        }

        int pressedKey = -1;
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean p = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
            if (p && !prevKeys[k] && pressedKey == -1) pressedKey = k;
            prevKeys[k] = p;
        }
        if (binding != null && pressedKey != -1) {
            if (pressedKey == GLFW.GLFW_KEY_BACKSPACE || pressedKey == GLFW.GLFW_KEY_DELETE) {
                binding.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else if (pressedKey != GLFW.GLFW_KEY_ESCAPE) {
                binding.setKey(pressedKey);
            }
            binding = null;
            ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
        } else if (bindingSetting != null && pressedKey != -1) {
            if (pressedKey == GLFW.GLFW_KEY_BACKSPACE || pressedKey == GLFW.GLFW_KEY_DELETE) {
                bindingSetting.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else if (pressedKey != GLFW.GLFW_KEY_ESCAPE) {
                bindingSetting.setKey(pressedKey);
            }
            bindingSetting = null;
            ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
        } else if (binding == null && bindingSetting == null && !input.isFocused() && pressedKey == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return;
        }

        TextInput.Event ev = input.update();
        if (input.isFocused()) {
            if (ev == TextInput.Event.CHANGED && focusedSetting != null) focusedSetting.setValue(input.text());
            if (ev == TextInput.Event.ENTER || ev == TextInput.Event.ESCAPE) {
                input.blur();
                focusedSetting = null;
            }
        }

        double[] cx = new double[1], cy = new double[1];
        GLFW.glfwGetCursorPos(handle, cx, cy);
        mx = (int) (cx[0] * window.getFramebufferWidth() / (double) window.getWidth());
        my = (int) (cy[0] * window.getFramebufferHeight() / (double) window.getHeight());

        S = NVGRenderer.scale();
        a = open.update(1f);
        NVGRenderer.frame(this::draw);
    }

    // ---------- малювання ----------

    private void draw() {
        fieldHit = false;
        int sw = NVGRenderer.screenW(), sh = NVGRenderer.screenH();
        float pw = Math.min(880f * S, sw - 40f), ph = Math.min(560f * S, sh - 40f);
        float px = (sw - pw) / 2f;
        float py = (sh - ph) / 2f + (1f - a) * 26f * S;
        float pad = 26f * S, headH = 74f * S, rad = 26f * S;
        float line = Math.max(1f, S);
        int acc = Theme.accent(), acc2 = Theme.accent2();

        NVGRenderer.alpha(1f);
        NVGRenderer.roundedRect(0f, 0f, sw, sh, 0f, Render2DUtil.withAlpha(0xFF04030A, 0.42f * a));
        NVGRenderer.alpha(a);
        NVGRenderer.glass(px, py, pw, ph, rad, S);

        float listTop = py + headH + 4f * S;
        float listBottom = py + ph - 44f * S;

        float sa = settingsAnim.update(settingsModule != null ? 1f : 0f);
        if (settingsModule != null) shown = settingsModule;
        else if (sa < 0.01f) shown = null;
        if (shown != lastShown) {
            settingsScrollTarget = 0f;
            settingsScrollAnim.set(0f);
            lastShown = shown;
        }
        boolean interactive = settingsModule != null && sa > 0.6f;
        float setW = 360f * S;
        float ox = px + pw - setW - 18f * S + (1f - sa) * 50f * S;
        float oy = listTop, oh = listBottom - listTop;
        boolean overSettings = interactive && in(ox, oy, setW, oh);
        overDrawer = overSettings;

        // ----- шапка: логотип, назва, вкладки, Profile -----
        float tileY = py + 20f * S;
        NVGRenderer.roundedGradientDiag(px + pad, tileY, 36f * S, 36f * S, 12f * S, acc, acc2);
        NVGRenderer.textCentered(BOLD, 20f * S, "V", px + pad + 18f * S, tileY + 18f * S, 0xFFFFFFFF);

        String title = "Vladik Visuals";
        float titleFs = 19f * S;
        float titleW = NVGRenderer.textWidth(BOLD, titleFs, title);
        NVGRenderer.text(BOLD, titleFs, title, px + pad + 48f * S, tileY + 18f * S, Theme.TEXT);

        Category[] cats = Category.values();
        float tabFs = 16f * S, tabH = 38f * S, tabY = py + 19f * S;
        float[] tw = new float[cats.length], tpos = new float[cats.length];
        float curX = px + pad + 48f * S + titleW + 32f * S;
        for (int i = 0; i < cats.length; i++) {
            tw[i] = NVGRenderer.textWidth(BOLD, tabFs, cats[i].getDisplayName()) + 34f * S;
            tpos[i] = curX;
            curX += tw[i] + 6f * S;
            if (cats[i] == current && !showConfigs) {
                tabX.update(tpos[i]);
                tabW.update(tw[i]);
            }
        }
        NVGRenderer.roundedGradientDiag(tabX.get(), tabY, tabW.get(), tabH, tabH / 2f,
                Render2DUtil.withAlpha(acc, 0.92f), Render2DUtil.withAlpha(acc2, 0.92f));
        for (int i = 0; i < cats.length; i++) {
            boolean hov = !overSettings && in(tpos[i], tabY, tw[i], tabH);
            float h = anim("tab" + i, hov ? 1f : 0f);
            boolean sel = cats[i] == current && !showConfigs;
            if (!sel && h > 0.01f) {
                NVGRenderer.roundedRect(tpos[i], tabY, tw[i], tabH, tabH / 2f, Render2DUtil.withAlpha(0xFFFFFFFF, 0.09f * h));
            }
            NVGRenderer.textCentered(BOLD, tabFs, cats[i].getDisplayName(), tpos[i] + tw[i] / 2f, tabY + tabH / 2f,
                    sel ? 0xFFFFFFFF : Render2DUtil.lerpColor(Theme.TEXT_DIM, Theme.TEXT, h));
            if (hov && leftClick) {
                current = cats[i];
                showConfigs = false;
                scrollTarget = 0f;
                settingsModule = null;
                openDropdown = null;
            }
        }

        // Configs tab
        String configsLabel = "Configs";
        float configsTabW = NVGRenderer.textWidth(BOLD, tabFs, configsLabel) + 34f * S;
        float configsTabX = curX + 6f * S;
        boolean configsHov = !overSettings && in(configsTabX, tabY, configsTabW, tabH);
        float configsTabAnim = anim("tabConfigs", configsHov ? 1f : 0f);
        boolean configsSel = showConfigs;
        if (configsSel) {
            tabX.update(configsTabX);
            tabW.update(configsTabW);
        } else if (configsTabAnim > 0.01f) {
            NVGRenderer.roundedRect(configsTabX, tabY, configsTabW, tabH, tabH / 2f, Render2DUtil.withAlpha(0xFFFFFFFF, 0.09f * configsTabAnim));
        }
        NVGRenderer.textCentered(BOLD, tabFs, configsLabel, configsTabX + configsTabW / 2f, tabY + tabH / 2f,
                configsSel ? 0xFFFFFFFF : Render2DUtil.lerpColor(Theme.TEXT_DIM, Theme.TEXT, configsTabAnim));
        if (configsHov && leftClick) {
            showConfigs = true;
            scrollTarget = 0f;
            settingsModule = null;
            openDropdown = null;
        }
        curX = configsTabX + configsTabW;

        NVGRenderer.roundedRect(px + pad, py + headH, pw - pad * 2f, line, 0f, 0x14FFFFFF);

        // ----- список модулів або конфігів -----
        if (showConfigs) {
            renderConfigs(px, py, pw, ph, pad, headH, listTop, listBottom, S, a, acc, acc2);
        } else {
            List<Module> mods = manager.getByCategory(current);
            float gap = 12f * S, rowH = 58f * S;
            float colW = (pw - pad * 2f - gap) / 2f;
            int rows = (mods.size() + 1) / 2;
            float contentH = rows * (rowH + gap) - gap;
            float maxScroll = Math.max(0f, contentH - (listBottom - listTop));
            scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
            float scroll = scrollAnim.update(scrollTarget);
            boolean mouseInList = my >= listTop && my < listBottom;

            NVGRenderer.scissor(px, listTop, pw, listBottom - listTop);
            for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            float rx = px + pad + (i % 2) * (colW + gap);
            float ry = listTop + (i / 2) * (rowH + gap) - scroll;
            if (ry + rowH < listTop || ry > listBottom) continue;
            float cy = ry + rowH / 2f;

            boolean hov = mouseInList && !overSettings && in(rx, ry, colW, rowH);
            float hv = anim(m.getName() + ":card", hov ? 1f : 0f);
            float en = (float) m.toggleAnimation.get();

            NVGRenderer.roundedRect(rx, ry, colW, rowH, 18f * S, Render2DUtil.lerpColor(0x14FFFFFF, 0x26FFFFFF, hv));
            if (en > 0.01f) {
                NVGRenderer.roundedGradientDiag(rx, ry, colW, rowH, 18f * S,
                        Render2DUtil.withAlpha(acc, 0.22f * en), Render2DUtil.withAlpha(acc2, 0.06f * en));
            }
            NVGRenderer.roundedOutline(rx, ry, colW, rowH, 18f * S, line,
                    Render2DUtil.lerpColor(0x14FFFFFF, 0x558A6CFF, en));

            NVGRenderer.text(BOLD, 17f * S, m.getName(), rx + 22f * S, cy,
                    Render2DUtil.lerpColor(0xFFB9B6CE, 0xFFFFFFFF, Math.max(en, hv * 0.6f)));

            float swX = rx + colW - 22f * S - 50f * S;
            drawSwitch(swX, cy - 14f * S, en);

            float dx = swX - 14f * S - 34f * S;
            boolean dotsHov = mouseInList && !overSettings && in(dx, cy - 17f * S, 34f * S, 34f * S);
            float dv = anim(m.getName() + ":dots", (dotsHov || settingsModule == m) ? 1f : 0f);
            if (dv > 0.01f) {
                NVGRenderer.roundedRect(dx, cy - 17f * S, 34f * S, 34f * S, 11f * S, Render2DUtil.withAlpha(0xFFFFFFFF, 0.10f * dv));
            }
            int dotCol = Render2DUtil.lerpColor(Theme.TEXT_DIM, Theme.TEXT, dv);
            for (int d = -1; d <= 1; d++) {
                NVGRenderer.circle(dx + 17f * S + d * 7f * S, cy, 2.3f * S, dotCol);
            }

            if (m.getKey() != GLFW.GLFW_KEY_UNKNOWN || binding == m) {
                String bt = binding == m ? "..." : KeyNames.of(m.getKey());
                NVGRenderer.textRight(REG, 13f * S, bt, dx - 10f * S, cy, Theme.TEXT_DIM);
            }

            if (mouseInList && !overSettings) {
                if (leftClick && dotsHov) {
                    settingsModule = (settingsModule == m) ? null : m;
                } else if (leftClick && hov) {
                    m.toggle();
                } else if (rightClick && hov) {
                    binding = (binding == m) ? null : m;
                }
                if (leftClick) openDropdown = null;
            }
        }
        NVGRenderer.resetScissor();
        }

        // ----- картка налаштувань -----
        if (sa > 0.01f && shown != null) {
            NVGRenderer.alpha(a * sa);
            NVGRenderer.glass(ox, oy, setW, oh, 22f * S, S);

            float x0 = ox + 24f * S, x1 = ox + setW - 24f * S;
            NVGRenderer.text(BOLD, 21f * S, shown.getName(), x0, oy + 32f * S, Theme.TEXT);
            NVGRenderer.text(REG, 13f * S, shown.getDescription(), x0, oy + 56f * S, Theme.TEXT_DIM);

            boolean closeHov = interactive && in(ox + setW - 52f * S, oy + 14f * S, 34f * S, 34f * S);
            float cv = anim("close", closeHov ? 1f : 0f);
            NVGRenderer.roundedRect(ox + setW - 52f * S, oy + 14f * S, 34f * S, 34f * S, 11f * S,
                    Render2DUtil.withAlpha(0xFFFFFFFF, 0.10f * cv));
            NVGRenderer.textCentered(BOLD, 22f * S, "×", ox + setW - 35f * S, oy + 31f * S,
                    Render2DUtil.lerpColor(Theme.TEXT_DIM, Theme.TEXT, cv));
            if (closeHov && leftClick) {
                settingsModule = null;
                openDropdown = null;
            }

            // прокручувана область з налаштуваннями
            float cTop = oy + 84f * S, cBottom = oy + oh - 10f * S;
            boolean ca = interactive && my >= cTop && my <= cBottom;
            float sScroll = settingsScrollAnim.update(settingsScrollTarget);
            NVGRenderer.scissor(ox, cTop, setW, cBottom - cTop);

            float ry = oy + 90f * S - sScroll;
            for (Setting<?> st : shown.getSettings()) {
                if (!st.isVisible()) continue;
                String key = shown.getName() + ":" + st.getName();

                if (st instanceof BooleanSetting bs) {
                    float cy = ry + 15f * S;
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, cy, Theme.TEXT_MID);
                    drawSwitch(x1 - 50f * S, cy - 14f * S, anim(key, bs.isEnabled() ? 1f : 0f));
                    if (ca && leftClick && in(x1 - 56f * S, cy - 18f * S, 62f * S, 36f * S)) {
                        bs.toggle();
                        ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
                    }
                    ry += 48f * S;

                } else if (st instanceof ModeSetting ms) {
                    float cy = ry + 15f * S;
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, cy, Theme.TEXT_MID);
                    String v = ms.getValue();
                    // Wider minimum width for long names with emojis
                    float pwm = Math.max(NVGRenderer.textWidth(BOLD, 14f * S, v) + 38f * S, 180f * S);
                    boolean hv = ca && in(x1 - pwm, cy - 16f * S, pwm, 32f * S);
                    float h2 = anim(key, hv ? 1f : 0f);
                    boolean isOpen = openDropdown == ms;
                    NVGRenderer.roundedRect(x1 - pwm, cy - 16f * S, pwm, 32f * S, isOpen ? 16f * S : 16f * S,
                            Render2DUtil.lerpColor(0x1FFFFFFF, 0x3DFFFFFF, isOpen ? 1f : h2));
                    NVGRenderer.roundedOutline(x1 - pwm, cy - 16f * S, pwm, 32f * S, 16f * S, line, isOpen ? 0x88FFFFFF : 0x22FFFFFF);

                    // Character indicator on main dropdown button
                    float indicatorX = x1 - pwm + 16f * S;
                    float indicatorR = 7f * S;
                    int indicatorColor = Theme.getIndicatorColor(v);
                    NVGRenderer.circle(indicatorX, cy, indicatorR, indicatorColor);
                    NVGRenderer.circle(indicatorX, cy, indicatorR * 0.45f, 0xFFFFFFFF);

                    // Text next to indicator
                    float textX = indicatorX + indicatorR + 10f * S;
                    NVGRenderer.text(BOLD, 14f * S, v, textX, cy, isOpen ? 0xFFFFFFFF : acc2);
                    // Dropdown arrow
                    float arrowX = x1 - 14f * S;
                    NVGRenderer.textCentered(BOLD, 12f * S, isOpen ? "▲" : "▼", arrowX, cy, isOpen ? 0xFFFFFFFF : Theme.TEXT_MID);
                    if (hv && leftClick) {
                        if (openDropdown == ms) {
                            openDropdown = null;
                        } else {
                            openDropdown = ms;
                            dropdownSelection = -1;
                        }
                    }
                    ry += 48f * S;

                    // Render dropdown options
                    if (isOpen) {
                        String[] modes = ms.getModes();
                        float optH = 28f * S;
                        float optY = cy + 32f * S;
                        // Wider dropdown for long names with emojis + character indicator space
                        float optW = Math.max(pwm, 200f * S);
                        float optX = x1 - optW;
                        float totalH = modes.length * optH + 8f * S;

                        // Background
                        NVGRenderer.roundedRect(optX, optY - 4f * S, optW, totalH, 12f * S, 0xF0181622);
                        NVGRenderer.roundedOutline(optX, optY - 4f * S, optW, totalH, 12f * S, line, 0x44FFFFFF);

                        for (int mi = 0; mi < modes.length; mi++) {
                            float myOpt = optY + mi * optH;
                            boolean hover = ca && in(optX, myOpt, optW, optH);
                            if (hover) {
                                NVGRenderer.roundedRect(optX, myOpt, optW, optH, 8f * S, 0x3DFFFFFF);
                                dropdownSelection = mi;
                            }
                            boolean selected = modes[mi].equals(v);

                            // Character indicator (colored circle) on the left
                            {
                                float indX = optX + 16f * S;
                                float indY = myOpt + optH / 2f;
                                float indR = 7f * S;
                                int indColor = Theme.getIndicatorColor(modes[mi]);
                                NVGRenderer.circle(indX, indY, indR, indColor);
                                // White inner dot for style
                                NVGRenderer.circle(indX, indY, indR * 0.45f, 0xFFFFFFFF);

                                // Text next to indicator
                                float tx = indX + indR + 12f * S;
                                NVGRenderer.text(BOLD, 14f * S, modes[mi], tx, myOpt + optH / 2f,
                                        selected ? acc2 : (hover ? 0xFFFFFFFF : Theme.TEXT));
                            }
                            if (hover && leftClick) {
                                ms.setMode(modes[mi]);
                                openDropdown = null;
                                ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
                            }
                        }
                        // Close dropdown if click outside
                        if (leftClick && !in(optX, optY - 4f * S, optW, totalH) && !hv) {
                            openDropdown = null;
                        }
                    }

                } else if (st instanceof NumberSetting ns) {
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, ry + 14f * S, Theme.TEXT_MID);
                    NVGRenderer.textRight(BOLD, 15f * S, fmt(ns.getValue()), x1, ry + 14f * S, Theme.TEXT);
                    float ty = ry + 40f * S, bw = x1 - x0;
                    float t = (float) Math.max(0, Math.min(1, (ns.getValue() - ns.getMin()) / (ns.getMax() - ns.getMin())));
                    NVGRenderer.roundedRect(x0, ty - 3f * S, bw, 6f * S, 3f * S, 0x26FFFFFF);
                    NVGRenderer.roundedGradientH(x0, ty - 3f * S, Math.max(6f * S, bw * t), 6f * S, 3f * S, acc, acc2);
                    NVGRenderer.circle(x0 + bw * t, ty, 13f * S, Render2DUtil.withAlpha(acc2, 0.25f));
                    NVGRenderer.circle(x0 + bw * t, ty, 8.5f * S, 0xFFFFFFFF);
                    if (ca && leftClick && in(x0 - 10f * S, ty - 16f * S, bw + 20f * S, 32f * S)) dragging = ns;
                    if (dragging == ns && left) {
                        double nt = Math.max(0, Math.min(1, (mx - x0) / bw));
                        ns.setValue(ns.getMin() + nt * (ns.getMax() - ns.getMin()));
                    }
                    if (dragging == ns && !left) {
                        ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
                    }
                    ry += 62f * S;

                } else if (st instanceof ColorSetting cs) {
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, ry + 14f * S, Theme.TEXT_MID);
                    NVGRenderer.roundedRect(x1 - 38f * S, ry + 2f * S, 38f * S, 24f * S, 8f * S, cs.getValue() | 0xFF000000);
                    NVGRenderer.roundedOutline(x1 - 38f * S, ry + 2f * S, 38f * S, 24f * S, 8f * S, line, 0x44FFFFFF);

                    float bh = 10f * S, bw = x1 - x0, inner = bw - bh, ty = ry + 46f * S;
                    int segs = 6;
                    for (int sIdx = 0; sIdx < segs; sIdx++) {
                        int c1 = Color.HSBtoRGB(sIdx / (float) segs, 0.7f, 1f) | 0xFF000000;
                        int c2 = Color.HSBtoRGB((sIdx + 1) / (float) segs, 0.7f, 1f) | 0xFF000000;
                        NVGRenderer.roundedGradientH(x0 + bh / 2f + inner * sIdx / segs, ty - bh / 2f,
                                inner / segs + 1f, bh, 0f, c1, c2);
                    }
                    int red = Color.HSBtoRGB(0f, 0.7f, 1f) | 0xFF000000;
                    NVGRenderer.circle(x0 + bh / 2f, ty, bh / 2f, red);
                    NVGRenderer.circle(x1 - bh / 2f, ty, bh / 2f, red);

                    float hue = Color.RGBtoHSB(cs.getRed(), cs.getGreen(), cs.getBlue(), null)[0];
                    NVGRenderer.circle(x0 + bh / 2f + inner * hue, ty, 10f * S, Render2DUtil.withAlpha(0xFF000000, 0.25f));
                    NVGRenderer.circle(x0 + bh / 2f + inner * hue, ty, 8.5f * S, 0xFFFFFFFF);

                    if (ca && leftClick && in(x0 - 10f * S, ty - 16f * S, bw + 20f * S, 32f * S)) dragging = cs;
                    if (dragging == cs && left) {
                        float nh = (float) Math.max(0, Math.min(1, (mx - (x0 + bh / 2f)) / inner));
                        cs.setValue(Color.HSBtoRGB(nh, 0.7f, 1f) | 0xFF000000);
                    }
                    if (dragging == cs && !left) {
                        ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
                    }
                    ry += 70f * S;

                } else if (st instanceof StringSetting ss) {
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, ry + 12f * S, Theme.TEXT_MID);
                    float fy = ry + 28f * S, fh = 36f * S, fw = x1 - x0;
                    boolean focused = input.isFocused(key);
                    Ui.field(x0, fy, fw, fh, focused ? input.text() : ss.getValue(), "type here", focused, S);
                    if (ca && leftClick && in(x0, fy, fw, fh)) {
                        fieldHit = true;
                        input.focus(key, ss.getValue(), ss.getMaxLength());
                        focusedSetting = ss;
                    }
                    if (focusedSetting == ss && !input.isFocused(key)) {
                        ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
                    }
                    ry += 76f * S;

                } else if (st instanceof KeyBindSetting kbs) {
                    float cy = ry + 15f * S;
                    NVGRenderer.text(REG, 15f * S, st.getName(), x0, cy, Theme.TEXT_MID);
                    String bt = bindingSetting == kbs ? "..." : kbs.getDisplayName();
                    float bpw = NVGRenderer.textWidth(BOLD, 14f * S, bt) + 38f * S;
                    boolean hv = ca && in(x1 - bpw, cy - 16f * S, bpw, 32f * S);
                    float h2 = anim(key, hv ? 1f : 0f);
                    NVGRenderer.roundedRect(x1 - bpw, cy - 16f * S, bpw, 32f * S, 16f * S,
                            Render2DUtil.lerpColor(0x1FFFFFFF, 0x3DFFFFFF, h2));
                    NVGRenderer.roundedOutline(x1 - bpw, cy - 16f * S, bpw, 32f * S, 16f * S, line, 0x22FFFFFF);
                    NVGRenderer.textCentered(BOLD, 14f * S, bt, x1 - bpw / 2f, cy, acc2);
                    if (hv && leftClick) {
                        bindingSetting = kbs;
                        focusedSetting = null;
                    }
                    ry += 48f * S;
                }
            }

            // бінд
            float cyb = ry + 15f * S;
            NVGRenderer.text(REG, 15f * S, "Bind", x0, cyb, Theme.TEXT_MID);
            String bt = binding == shown ? "..." :
                    (shown.getKey() == GLFW.GLFW_KEY_UNKNOWN ? "None" : KeyNames.of(shown.getKey()));
            float bpw = NVGRenderer.textWidth(BOLD, 14f * S, bt) + 38f * S;
            boolean bh2 = ca && in(x1 - bpw, cyb - 16f * S, bpw, 32f * S);
            float bv = anim("bind", bh2 ? 1f : 0f);
            NVGRenderer.roundedRect(x1 - bpw, cyb - 16f * S, bpw, 32f * S, 16f * S,
                    Render2DUtil.lerpColor(0x1FFFFFFF, 0x3DFFFFFF, bv));
            NVGRenderer.roundedOutline(x1 - bpw, cyb - 16f * S, bpw, 32f * S, 16f * S, line, 0x22FFFFFF);
            NVGRenderer.textCentered(BOLD, 14f * S, bt, x1 - bpw / 2f, cyb, acc2);
            if (bh2 && leftClick && bindingSetting == null) {
                binding = (binding == shown) ? null : shown;
            }
            if (binding == null && bindingSetting == null && shown.getKey() != GLFW.GLFW_KEY_UNKNOWN) {
                ConfigManager.autoSaveIfActive(VladikVisuals.getInstance().getModuleManager());
            }

            float contentH2 = (ry + 48f * S + sScroll) - (oy + 90f * S);
            NVGRenderer.resetScissor();
            float maxS = Math.max(0f, contentH2 - (cBottom - cTop));
            settingsScrollTarget = Math.max(0f, Math.min(maxS, settingsScrollTarget));
        }

        // renderConfigs is defined as a separate method below

        NVGRenderer.alpha(a);
        String hint = "ЛКМ: вкл/викл     ПКМ: бінд     ···: налаштування     RShift: закрити";
        NVGRenderer.textCentered(REG, 13f * S, hint, px + pw / 2f, py + ph - 22f * S, Theme.TEXT_DIM);
        NVGRenderer.alpha(1f);

        if (leftClick && !fieldHit && input.isFocused()) {
            input.blur();
            focusedSetting = null;
        }
    }

    // ---------- Configs tab rendering ----------
    private void renderConfigs(float px, float py, float pw, float ph, float pad, float headH,
                               float listTop, float listBottom, float S, float a, int acc, int acc2) {
        float line = Math.max(1f, S);
        float contentX = px + pad;
        float contentY = listTop;
        float contentW = pw - pad * 2f;
        float contentH = listBottom - listTop;

        // Configs card
        NVGRenderer.roundedRect(contentX, contentY, contentW, contentH, 20f * S, 0x14FFFFFF);
        NVGRenderer.roundedOutline(contentX, contentY, contentW, contentH, 20f * S, line, 0x1AFFFFFF);

        float ix = contentX + 22f * S, iw = contentW - 44f * S;
        NVGRenderer.text(BOLD, 19f * S, "Configs", ix, contentY + 30f * S, Theme.TEXT);
        String act = ConfigManager.active.isEmpty() ? "none" : ConfigManager.active;
        NVGRenderer.textRight(REG, 13f * S, "Active: " + act, contentX + contentW - 22f * S, contentY + 31f * S, Theme.TEXT_DIM);

        float fy = contentY + 56f * S, fh = 40f * S, bw = 84f * S, fw = iw - bw - 10f * S;
        boolean focused = input.isFocused("cfg");
        Ui.field(ix, fy, fw, fh, focused ? input.text() : ConfigManager.active, "config name", focused, S);
        if (leftClick && in(ix, fy, fw, fh)) {
            fieldHit = true;
            input.focus("cfg", ConfigManager.active, 24);
        }
        if (button("cfg:save", "Save", ix + fw + 10f * S, fy, bw, fh, true)) {
            String name = ConfigManager.sanitize(input.isFocused("cfg") ? input.text() : ConfigManager.active);
            if (!name.isEmpty() && ConfigManager.save(name, manager)) {
                ConfigManager.active = name;
                ConfigManager.manualSaveMode = false; // вимкнути режим ручного збереження після ручного сейву
                ConfigManager.saveState();
                if (input.isFocused("cfg")) input.blur();
            }
        }

        float ly = fy + fh + 16f * S, lh = contentY + contentH - ly - 14f * S, rowH = 48f * S;
        List<String> cfgs = ConfigManager.list();
        float listContent = cfgs.size() * rowH;
        float maxScroll = Math.max(0f, listContent - lh);
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
        float scroll = scrollAnim.get();

        float clipTop = ly, clipBottom = ly + lh;
        NVGRenderer.scissor(contentX, ly, contentW, lh);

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
                NVGRenderer.roundedOutline(ix, ry, iw, rh, 14f * S, line, Render2DUtil.withAlpha(Theme.accent2(), 0.6f));
            }
            NVGRenderer.text(BOLD, 15f * S, n, ix + 18f * S, cy, Theme.TEXT);

            float bh = 30f * S, by = cy - bh / 2f;
            float delX = ix + iw - 12f * S - 34f * S;
            if (button("cfg:del:" + n, "×", delX, by, 34f * S, bh, false)) doDel = n;
            if (button("cfg:load:" + n, isActive ? "Loaded" : "Load", delX - 8f * S - 78f * S, by, 78f * S, bh, !isActive)) doLoad = n;
        }
        NVGRenderer.resetScissor();

        if (doLoad != null) {
            if (ConfigManager.load(doLoad, manager)) {
                ConfigManager.active = doLoad;
                ConfigManager.saveState();
            }
        }
        if (doDel != null) {
            ConfigManager.delete(doDel);
            if (doDel.equals(ConfigManager.active)) {
                ConfigManager.active = "";
                ConfigManager.saveState();
            }
        }
    }
}