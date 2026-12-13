package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.Draw3D;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;

public class TargetEsp extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Ghosts", "Ghosts", "Square", "Ring", "Box"));
    private final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.4, 3.0, 0.05));
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.2, 4.0, 0.1));
    private final NumberSetting hideDelay = add(new NumberSetting("Hide delay (s)", 2.5, 1, 10, 0.5));
    private final BooleanSetting hitFlash = add(new BooleanSetting("Hit flash", true));
    private final BooleanSetting rainbow = add(new BooleanSetting("Rainbow", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final Animation visAnim = new Animation(Easing.EASE_OUT_CUBIC, 280);
    private LivingEntity target;
    private long lastSeen;
    private double phase;

    private final float[] a = new float[3];
    private final float[] px = new float[64], py = new float[64];
    private final boolean[] vis = new boolean[64];
    private final float[] qx = new float[4], qy = new float[4];

    public TargetEsp() {
        super("TargetESP", "Ефект навколо цілі, яку б'єш", Category.WORLD);
        setEnabled(true);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (isEnabled() && player == mc.player && entity instanceof LivingEntity le) {
                target = le;
                lastSeen = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        if (mc.crosshairTarget instanceof EntityHitResult ehr
                && ehr.getEntity() instanceof LivingEntity le && le != mc.player) {
            target = le;
            lastSeen = System.currentTimeMillis();
        }
    }

    @Override
    public boolean usesNVG() { return true; }

    private static int hue(float h) {
        return Color.HSBtoRGB(h, 0.55f, 1f) | 0xFF000000;
    }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        boolean show = target != null && target.isAlive()
                && System.currentTimeMillis() - lastSeen < (long) (hideDelay.getValue() * 1000);
        visAnim.run(show ? 1.0 : 0.0);
        float v = (float) visAnim.get() * (float) toggleAnimation.get();
        if (v < 0.01f || target == null) return;
        if (!Projector.update()) return;

        phase += AnimationUtil.dt() * speed.getFloat();
        float t = (float) phase;
        float S = NVGRenderer.scale();

        Vec3d p = target.getLerpedPos(Projector.partial());
        float h = target.getHeight(), w = target.getWidth();

        int base = rainbow.isEnabled() ? hue((t * 0.08f) % 1f) : (accent.getValue() | 0xFF000000);
        float hurt = hitFlash.isEnabled() ? Math.min(1f, target.hurtTime / 10f) : 0f;
        int col = Render2DUtil.lerpColor(base, 0xFFFF4D4D, hurt);

        NVGRenderer.additive(true);
        switch (mode.getValue()) {
            case "Square" -> square(p, h, col, v, S, t, hurt);
            case "Ring" -> ring(p, h, w, col, v, S, t);
            case "Box" -> box(p, h, w, col, v, S, t);
            default -> ghosts(p, h, w, base, v, S, t, hurt);
        }
        NVGRenderer.additive(false);
    }

    // ---------- Square ----------
    private void square(Vec3d p, float h, int col, float v, float S, float t, float hurt) {
        if (!Projector.project(p.x, p.y + h * 0.5, p.z, a)) return;
        float half = a[2] * (0.35f + h * 0.28f) * size.getFloat()
                * (1f + hurt * 0.25f + 0.04f * (float) Math.sin(t * 3f));
        NVGRenderer.radialGlow(a[0], a[1], half * 1.8f, Render2DUtil.withAlpha(col, 0.16f * v));

        for (int layer = 0; layer < 2; layer++) {
            float hs = layer == 0 ? half : half * 0.62f;
            float ang = layer == 0 ? t * 1.6f : -t * 2.1f;
            float al = layer == 0 ? 1f : 0.75f;
            for (int i = 0; i < 4; i++) {
                double an = ang + Math.PI / 4 + i * Math.PI / 2;
                qx[i] = a[0] + (float) Math.cos(an) * hs * 1.4142f;
                qy[i] = a[1] + (float) Math.sin(an) * hs * 1.4142f;
            }
            if (layer == 0) {
                NVGRenderer.pathBegin();
                NVGRenderer.pathMove(qx[0], qy[0]);
                for (int i = 1; i < 4; i++) NVGRenderer.pathLine(qx[i], qy[i]);
                NVGRenderer.pathClose();
                NVGRenderer.pathFill(Render2DUtil.withAlpha(col, 0.08f * v));
            }
            float lw = (layer == 0 ? 2.2f : 1.6f) * S;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) & 3;
                Draw3D.glowLine(qx[i], qy[i], qx[j], qy[j], lw, col, v * al);
                NVGRenderer.circle(qx[i], qy[i], 3f * S, Render2DUtil.withAlpha(0xFFFFFFFF, 0.9f * v * al));
            }
        }
    }

    // ---------- Ring (ковзає по тілу) ----------
    private void ring(Vec3d p, float h, float w, int col, float v, float S, float t) {
        float r = (w * 0.5f + 0.4f) * size.getFloat();
        int n = 44;
        for (int k = 0; k < 5; k++) {
            float phase2 = (float) (Math.sin((t - k * 0.07f) * 1.4f) * 0.5 + 0.5);
            double y = p.y + 0.05 + phase2 * (h - 0.1);
            float al = (1f - k / 5f) * v;
            for (int i = 0; i <= n; i++) {
                double an = i * (Math.PI * 2 / n) + t * 0.8f;
                vis[i] = Projector.project(p.x + Math.cos(an) * r, y, p.z + Math.sin(an) * r, a);
                px[i] = a[0];
                py[i] = a[1];
            }
            for (int i = 0; i < n; i++) {
                if (!vis[i] || !vis[i + 1]) continue;
                if (k == 0) {
                    Draw3D.glowLine(px[i], py[i], px[i + 1], py[i + 1], 2.4f * S, col, al);
                } else {
                    NVGRenderer.line(px[i], py[i], px[i + 1], py[i + 1], (2.4f - k * 0.3f) * S,
                            Render2DUtil.withAlpha(col, 0.45f * al));
                }
            }
        }
    }

    // ---------- Box (обертовий 3D-куб) ----------
    private void box(Vec3d p, float h, float w, int col, float v, float S, float t) {
        float R = (w * 0.5f + 0.3f) * 1.4142f * size.getFloat();
        double y0 = p.y - 0.05, y1 = p.y + h + 0.05;
        for (int i = 0; i < 4; i++) {
            double an = t * 0.9f + Math.PI / 4 + i * Math.PI / 2;
            double x = p.x + Math.cos(an) * R, z = p.z + Math.sin(an) * R;
            if (!Projector.project(x, y0, z, a)) return;
            px[i] = a[0]; py[i] = a[1];
            if (!Projector.project(x, y1, z, a)) return;
            px[i + 4] = a[0]; py[i + 4] = a[1];
        }
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            Draw3D.glowLine(px[i], py[i], px[j], py[j], 1.8f * S, col, v);
            Draw3D.glowLine(px[i + 4], py[i + 4], px[j + 4], py[j + 4], 1.8f * S, col, v);
            Draw3D.glowLine(px[i], py[i], px[i + 4], py[i + 4], 1.8f * S, col, v * 0.8f);
            NVGRenderer.circle(px[i + 4], py[i + 4], 3f * S, Render2DUtil.withAlpha(0xFFFFFFFF, 0.9f * v));
        }
    }

    // ---------- Ghosts (духи з шлейфами) ----------
    private void ghosts(Vec3d p, float h, float w, int base, float v, float S, float t, float hurt) {
        float R = (w * 0.5f + 0.5f) * size.getFloat();
        int trail = 16;
        for (int g = 0; g < 3; g++) {
            int c;
            if (rainbow.isEnabled()) {
                c = hue((g / 3f + t * 0.05f) % 1f);
            } else {
                c = Render2DUtil.lerpColor(base, Theme.accent2(), g * 0.35f);
            }
            c = Render2DUtil.lerpColor(c, 0xFFFF4D4D, hurt);

            float hx = 0, hy = 0, hs = 0;
            boolean havePrev = false;
            float prevX = 0, prevY = 0;
            for (int k = 0; k <= trail; k++) {
                float tt = t - k * 0.045f;
                double an = tt * 2.1f + g * 2.0944f;
                double rr = R * (0.85 + 0.15 * Math.sin(tt * 1.7 + g));
                double y = p.y + h * (0.5 + 0.4 * Math.sin(tt * 1.3 + g * 2.1));
                if (!Projector.project(p.x + Math.cos(an) * rr, y, p.z + Math.sin(an) * rr, a)) {
                    havePrev = false;
                    continue;
                }
                if (k == 0) { hx = a[0]; hy = a[1]; hs = a[2]; }
                if (havePrev) {
                    float f = 1f - k / (float) trail;
                    NVGRenderer.line(prevX, prevY, a[0], a[1], 7f * S * f * size.getFloat(),
                            Render2DUtil.withAlpha(c, 0.16f * f * v));
                    NVGRenderer.line(prevX, prevY, a[0], a[1], 2.6f * S * f * size.getFloat(),
                            Render2DUtil.withAlpha(Render2DUtil.lerpColor(c, 0xFFFFFFFF, 0.5f), 0.85f * f * v));
                }
                prevX = a[0];
                prevY = a[1];
                havePrev = true;
            }
            if (hs > 0) {
                float orb = Math.max(3f * S, hs * 0.06f * size.getFloat());
                NVGRenderer.radialGlow(hx, hy, orb * 3.6f, Render2DUtil.withAlpha(c, 0.55f * v));
                NVGRenderer.circle(hx, hy, orb * 0.6f, Render2DUtil.withAlpha(0xFFFFFFFF, 0.95f * v));
            }
        }
    }
}