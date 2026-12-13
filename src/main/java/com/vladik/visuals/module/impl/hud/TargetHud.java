package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.gui.HudEditor;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;

public class TargetHud extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final NumberSetting hideDelay = add(new NumberSetting("Hide delay (s)", 2.5, 1, 10, 0.5));
    private final BooleanSetting showArmor = add(new BooleanSetting("Armor bar", true));
    private final BooleanSetting showItems = add(new BooleanSetting("Items", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final AnimationUtil.Smooth hp = new AnimationUtil.Smooth(1f, 10f);
    private final AnimationUtil.Smooth armor = new AnimationUtil.Smooth(0f, 10f);
    private final Animation visAnim = new Animation(Easing.EASE_OUT_CUBIC, 260);

    private LivingEntity target;
    private long lastSeen;

    private final ItemStack[] shownItems = new ItemStack[5];
    private final float[] itemX = new float[5];
    private float itemY, itemSize, itemsAlpha;

    public TargetHud() {
        super("TargetHUD", "Компактна плашка цілі з HP та бронею", Category.HUD);
        setDraggable(true);
        setEnabled(true);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (isEnabled() && player == mc.player && entity instanceof LivingEntity le) {
                setTarget(le);
            }
            return ActionResult.PASS;
        });
    }

    private void setTarget(LivingEntity le) {
        if (target != le) {
            target = le;
            hp.set(frac(le));
            armor.set(Math.min(1f, le.getArmor() / 20f));
        }
        lastSeen = System.currentTimeMillis();
    }

    private static float frac(LivingEntity e) {
        return Math.max(0f, Math.min(1f, e.getHealth() / Math.max(1f, e.getMaxHealth())));
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        if (mc.crosshairTarget instanceof EntityHitResult ehr
                && ehr.getEntity() instanceof LivingEntity le && le != mc.player) {
            setTarget(le);
        }
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        itemsAlpha = 0f;
        if (HudEditor.isEditing() && mc.player != null) {
            if (target == null || !target.isAlive()) setTarget(mc.player);
            lastSeen = System.currentTimeMillis();
        }

        float master = (float) toggleAnimation.get();
        boolean show = target != null && target.isAlive()
                && System.currentTimeMillis() - lastSeen < (long) (hideDelay.getValue() * 1000);
        visAnim.run(show ? 1.0 : 0.0);
        float v = (float) visAnim.get() * master;
        if (v < 0.01f || target == null) return;
        LivingEntity t = target;

        float hpV = hp.update(frac(t));
        float arV = armor.update(Math.min(1f, t.getArmor() / 20f));

        String name = t.getName().getString();
        if (name.length() > 14) name = name.substring(0, 13) + "..";

        float S = NVGRenderer.scale();
        int sw = NVGRenderer.screenW(), sh = NVGRenderer.screenH();
        float w = 220f * S, h = 62f * S;
        float x = sw / 2f + 70f * S + hudOffX;
        float baseY = sh / 2f + 48f * S + hudOffY;
        setBounds((int) x, (int) baseY, (int) w, (int) h);
        float y = baseY + (1f - v) * 12f * S;
        int acc = accent.getValue() | 0xFF000000;

        NVGRenderer.alpha(v);
        NVGRenderer.panel(x, y, w, h, 14f * S, S);

        // плитка з першою літерою (нейтральна у Glass, градієнт у Purple)
        float ts = 38f * S;
        float tx = x + 12f * S, ty = y + (h - ts) / 2f;
        if (Theme.isPurple()) {
            NVGRenderer.roundedGradientDiag(tx, ty, ts, ts, 12f * S, acc, Theme.accent2());
        } else {
            NVGRenderer.roundedRect(tx, ty, ts, ts, 12f * S, 0x26FFFFFF);
            NVGRenderer.roundedOutline(tx, ty, ts, ts, 12f * S, Math.max(1f, S), 0x40FFFFFF);
        }
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        NVGRenderer.textCentered(BOLD, 19f * S, letter, tx + ts / 2f, ty + ts / 2f, 0xFFFFFFFF);

        float cx0 = x + 60f * S;
        NVGRenderer.text(BOLD, 15f * S, name, cx0, y + 20f * S, Theme.TEXT);
        String hpText = Math.round(Math.max(0f, t.getHealth())) + " hp";
        NVGRenderer.textRight(REG, 13f * S, hpText, x + w - 12f * S, y + 20f * S, Theme.TEXT_MID);

        float bw = w - 60f * S - 12f * S, by = y + 34f * S, bh = 7f * S;
        NVGRenderer.roundedRect(cx0, by, bw, bh, bh / 2f, 0x26FFFFFF);
        float fw = Math.max(bh, bw * hpV);
        float mix = Math.max(0f, Math.min(1f, (hpV - 0.2f) / 0.3f));
        int c1 = Render2DUtil.lerpColor(0xFFEF4444, acc, mix);
        int c2 = Render2DUtil.lerpColor(0xFFFB923C, Theme.accent2(), mix);
        NVGRenderer.roundedGradientH(cx0, by, fw, bh, bh / 2f, c1, c2);

        if (showArmor.isEnabled()) {
            float ay = y + 47f * S, ah = 3f * S;
            NVGRenderer.roundedRect(cx0, ay, bw, ah, ah / 2f, 0x1AFFFFFF);
            float aw = bw * arV;
            if (aw > ah) NVGRenderer.roundedRect(cx0, ay, aw, ah, ah / 2f, 0xFFB5B9C6);
        }

        if (showItems.isEnabled()) {
            float cell = 26f * S, pw = 5 * cell + 10f * S, ph = 32f * S, py = y + h + 6f * S;
            NVGRenderer.panel(x, py, pw, ph, 10f * S, S);
            itemSize = 18f * S;
            itemY = py + (ph - itemSize) / 2f;
            shownItems[0] = t.getEquippedStack(EquipmentSlot.HEAD);
            shownItems[1] = t.getEquippedStack(EquipmentSlot.CHEST);
            shownItems[2] = t.getEquippedStack(EquipmentSlot.LEGS);
            shownItems[3] = t.getEquippedStack(EquipmentSlot.FEET);
            shownItems[4] = t.getMainHandStack();
            for (int i = 0; i < 5; i++) itemX[i] = x + 5f * S + i * cell + (cell - itemSize) / 2f;
            itemsAlpha = v;
        }
        NVGRenderer.alpha(1f);
    }

    @Override
    public void onRender2D(DrawContext ctx) {
        if (itemsAlpha < 0.5f) return;
        Render2DUtil.beginPixels(ctx);
        for (int i = 0; i < 5; i++) {
            if (shownItems[i] != null) {
                Render2DUtil.item(ctx, shownItems[i], (int) itemX[i], (int) itemY, (int) itemSize);
            }
        }
        Render2DUtil.endPixels(ctx);
    }
}