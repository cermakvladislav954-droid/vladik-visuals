package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.gui.HudEditor;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class ArmorHud extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;

    private final BooleanSetting durability = add(new BooleanSetting("Durability bar", true));
    private final BooleanSetting percent = add(new BooleanSetting("Percent", true));

    // розкладка, яку NanoVG-частина передає ванільній (для іконок предметів)
    private final List<ItemStack> shown = new ArrayList<>();
    private final float[] slotX = new float[4];
    private float itemY, itemSize, shownAlpha;

    public ArmorHud() {
        super("ArmorHUD", "Броня гравця з міцністю", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        shown.clear();
        shownAlpha = 0f;
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();

        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot s : slots) {
            ItemStack st = mc.player.getEquippedStack(s);
            if (!st.isEmpty()) shown.add(st);
        }
        if (shown.isEmpty()) {
            if (!HudEditor.isEditing()) return;
            shown.add(new ItemStack(Items.DIAMOND_HELMET));
            shown.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
            shown.add(new ItemStack(Items.DIAMOND_LEGGINGS));
            shown.add(new ItemStack(Items.DIAMOND_BOOTS));
        }

        float S = NVGRenderer.scale();
        float cell = 54f * S, isz = 28f * S;
        boolean dur = durability.isEnabled(), pct = percent.isEnabled();

        float h = 12f * S + isz + 8f * S;
        if (dur) h += 8f * S;
        if (pct) h += 14f * S;
        h += 8f * S;
        float w = shown.size() * cell + 12f * S;

        float x = (NVGRenderer.screenW() - w) / 2f + hudOffX;
        float baseY = NVGRenderer.screenH() - Render2DUtil.guiScale() * 66f - h + hudOffY;
        setBounds((int) x, (int) baseY, (int) w, (int) h);
        float y = baseY + (1f - a) * 12f * S;

        NVGRenderer.alpha(a);
        NVGRenderer.panel(x, y, w, h, 14f * S, S);

        itemY = y + 12f * S;
        itemSize = isz;
        shownAlpha = a;

        for (int i = 0; i < shown.size(); i++) {
            ItemStack st = shown.get(i);
            float cx = x + 6f * S + i * cell;
            slotX[i] = cx + (cell - isz) / 2f;

            float frac = st.isDamageable()
                    ? 1f - st.getDamage() / (float) Math.max(1, st.getMaxDamage()) : 1f;
            frac = Math.max(0f, Math.min(1f, frac));
            int col = Color.HSBtoRGB(frac * 0.33f, 0.75f, 1f) | 0xFF000000;

            float ty = y + 12f * S + isz + 8f * S;
            if (dur && st.isDamageable()) {
                float bw = cell - 22f * S;
                NVGRenderer.roundedRect(cx + 11f * S, ty, bw, 4f * S, 2f * S, Theme.OFF);
                NVGRenderer.roundedRect(cx + 11f * S, ty, Math.max(3f * S, bw * frac), 4f * S, 2f * S, col);
            }
            if (dur) ty += 8f * S;
            if (pct && st.isDamageable()) {
                NVGRenderer.textCentered(REG, 12f * S, Math.round(frac * 100) + "%", cx + cell / 2f, ty + 7f * S,
                        Theme.TEXT_MID);
            }
        }
        NVGRenderer.alpha(1f);
    }

    @Override
    public void onRender2D(DrawContext ctx) {
        if (shown.isEmpty() || shownAlpha < 0.5f) return;
        Render2DUtil.beginPixels(ctx);
        for (int i = 0; i < shown.size(); i++) {
            Render2DUtil.item(ctx, shown.get(i), (int) slotX[i], (int) itemY, (int) itemSize);
        }
        Render2DUtil.endPixels(ctx);
    }
}