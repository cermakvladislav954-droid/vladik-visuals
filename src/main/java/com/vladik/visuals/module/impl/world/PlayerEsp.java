package com.vladik.visuals.module.impl.world;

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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;

public class PlayerEsp extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final ModeSetting style = add(new ModeSetting("Style", "Corners", "Corners", "Full"));
    private final NumberSetting range = add(new NumberSetting("Range", 64, 10, 200, 1));
    private final BooleanSetting health = add(new BooleanSetting("Health bar", true));
    private final BooleanSetting name = add(new BooleanSetting("Name", true));
    private final BooleanSetting distance = add(new BooleanSetting("Distance", true));
    private final BooleanSetting tracers = add(new BooleanSetting("Tracers", false));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final float[] r = new float[4];
    private final float[] tmp = new float[3];

    public PlayerEsp() {
        super("PlayerESP", "Рамка, HP, нік і трасери для гравців", Category.WORLD);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null || mc.world == null || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float partial = Projector.partial();
        int acc = accent.getValue() | 0xFF000000;
        float W = NVGRenderer.screenW(), H = NVGRenderer.screenH();

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive() || le instanceof ArmorStandEntity) continue;
            boolean isPlayer = le instanceof PlayerEntity;
            if (!isPlayer && !mobs.isEnabled()) continue;

            float dist = mc.player.distanceTo(le);
            if (dist > range.getValue()) continue;

            Vec3d p = le.getLerpedPos(partial);
            float w = le.getWidth(), h = le.getHeight();
            if (!Draw3D.screenRect(p.x - w / 2, p.y, p.z - w / 2, p.x + w / 2, p.y + h, p.z + w / 2, r)) continue;

            float far = (float) Math.max(0, Math.min(1, 1 - (dist - range.getValue() * 0.7) / (range.getValue() * 0.3)));
            float al = master * far;
            float pad = 2f * S;
            float x0 = r[0] - pad, y0 = r[1] - pad, x1 = r[2] + pad, y1 = r[3] + pad;
            float bw = x1 - x0, bh = y1 - y0;
            float cx = (x0 + x1) / 2f;
            int col = isPlayer ? acc : 0xFFFFB454;

            NVGRenderer.alpha(al);

            if (tracers.isEnabled()) {
                NVGRenderer.additive(true);
                Draw3D.glowLine(W / 2f, H, cx, y1, 1.4f * S, col, 0.6f);
                NVGRenderer.additive(false);
            }

            // рамка (темна підкладка + колір)
            float lw = Math.max(1.5f, 2f * S);
            if (style.is("Full")) {
                NVGRenderer.roundedOutline(x0 - 1, y0 - 1, bw + 2, bh + 2, 4f * S, lw + 2f * S, 0x66000000);
                NVGRenderer.roundedOutline(x0, y0, bw, bh, 4f * S, lw, col);
            } else {
                float len = Math.min(bw, bh) * 0.28f;
                for (int pass = 0; pass < 2; pass++) {
                    float width = pass == 0 ? lw + 2f * S : lw;
                    int c = pass == 0 ? 0x66000000 : col;
                    NVGRenderer.line(x0, y0, x0 + len, y0, width, c);
                    NVGRenderer.line(x0, y0, x0, y0 + len, width, c);
                    NVGRenderer.line(x1, y0, x1 - len, y0, width, c);
                    NVGRenderer.line(x1, y0, x1, y0 + len, width, c);
                    NVGRenderer.line(x0, y1, x0 + len, y1, width, c);
                    NVGRenderer.line(x0, y1, x0, y1 - len, width, c);
                    NVGRenderer.line(x1, y1, x1 - len, y1, width, c);
                    NVGRenderer.line(x1, y1, x1, y1 - len, width, c);
                }
            }

            // смужка HP зліва
            if (health.isEnabled()) {
                float frac = Math.max(0f, Math.min(1f, le.getHealth() / Math.max(1f, le.getMaxHealth())));
                float bx = x0 - 7f * S, bt = 3.5f * S;
                NVGRenderer.roundedRect(bx, y0, bt, bh, bt / 2f, 0x77000000);
                int hc = Color.HSBtoRGB(frac * 0.33f, 0.75f, 1f) | 0xFF000000;
                NVGRenderer.roundedRect(bx, y1 - bh * frac, bt, bh * frac, bt / 2f, hc);
            }

            // нік над рамкою
            if (name.isEnabled()) {
                String nm = le.getName().getString();
                float fs = 13f * S, tw = NVGRenderer.textWidth(BOLD, fs, nm);
                float ph = 20f * S;
                NVGRenderer.roundedRect(cx - tw / 2f - 8f * S, y0 - ph - 4f * S, tw + 16f * S, ph, ph / 2f, Theme.bgBottom());
                NVGRenderer.textCentered(BOLD, fs, nm, cx, y0 - ph / 2f - 4f * S, 0xFFFFFFFF);
            }

            // дистанція під рамкою
            if (distance.isEnabled()) {
                NVGRenderer.textCentered(REG, 12f * S, Math.round(dist) + "m", cx, y1 + 10f * S, Theme.TEXT_MID);
            }
        }
        NVGRenderer.alpha(1f);
    }
}