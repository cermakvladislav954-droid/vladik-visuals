package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.util.Arm;

public class GlassHotbar extends Module {
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));
    private final NumberSetting opacity = add(new NumberSetting("Opacity", 0.75, 0.2, 1.0, 0.05));

    private final AnimationUtil.Smooth selX = new AnimationUtil.Smooth(0f, 22f);
    private boolean first = true;

    public GlassHotbar() {
        super("Hotbar", "Скляний хотбар зі слайдом виділення", Category.HUD);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();
        var window = mc.getWindow();
        float gs = (float) window.getScaleFactor();
        int scaledW = window.getScaledWidth();
        int scaledH = window.getScaledHeight();

        // ті самі координати, що й у ванільного хотбара, тож предмети лягають рівно
        float left = (scaledW / 2 - 91) * gs;
        float top = (scaledH - 22) * gs;
        float w = 182f * gs, h = 22f * gs;
        float line = Math.max(1f, gs * 0.6f);
        float op = opacity.getFloat();
        int acc = accent.getValue() | 0xFF000000;

        int sel = mc.player.getInventory().getSelectedSlot();
        float targetX = left + (sel * 20f - 1f) * gs;
        if (first) {
            selX.set(targetX);
            first = false;
        }
        float sx = selX.update(targetX);

        NVGRenderer.alpha(a);

        // основна панель
        NVGRenderer.shadow(left, top, w, h, 8f * gs, 12f * gs, 3f * gs, 0x66000000);
        NVGRenderer.roundedGradient(left, top, w, h, 8f * gs,
                Theme.bgTop(), Theme.bgBottom());
        NVGRenderer.roundedOutline(left, top, w, h, 8f * gs, line, 0x30FFFFFF);

        // клітинки
        for (int i = 0; i < 9; i++) {
            NVGRenderer.roundedRect(left + (2f + i * 20f) * gs, top + 2f * gs, 18f * gs, 18f * gs,
                    5f * gs, 0x14FFFFFF);
        }

        // друга рука
        if (!mc.player.getOffHandStack().isEmpty()) {
            boolean left_ = mc.player.getMainArm() == Arm.RIGHT;
            float ox = left_ ? left - 29f * gs : left + w;
            float oy = (scaledH - 23) * gs;
            NVGRenderer.roundedGradient(ox, oy, 29f * gs, 24f * gs, 8f * gs,
                    Theme.bgTop(), Theme.bgBottom());
            NVGRenderer.roundedOutline(ox, oy, 29f * gs, 24f * gs, 8f * gs, line, 0x30FFFFFF);
            NVGRenderer.roundedRect(ox + 4f * gs, oy + 3f * gs, 20f * gs, 18f * gs, 5f * gs, 0x14FFFFFF);
        }

        // виділення активного слота (плавно їде до нового)
        float selY = top - 1f * gs, selW = 24f * gs, selH = 23f * gs;
        NVGRenderer.glow(sx, selY, selW, selH, 7f * gs, 8f * gs, Render2DUtil.withAlpha(acc, 0.35f));
        NVGRenderer.roundedRect(sx, selY, selW, selH, 7f * gs, Render2DUtil.withAlpha(acc, 0.28f));
        NVGRenderer.roundedOutline(sx, selY, selW, selH, 7f * gs, Math.max(1f, gs * 0.8f),
                Render2DUtil.withAlpha(Theme.accent2(), 0.95f));

        NVGRenderer.alpha(1f);
    }
}