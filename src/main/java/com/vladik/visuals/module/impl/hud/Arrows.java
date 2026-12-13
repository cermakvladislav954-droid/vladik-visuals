package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;

public class Arrows extends Module {
    private final NumberSetting radius = add(new NumberSetting("Radius", 130, 60, 400, 5));
    private final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 2.5, 0.1));
    private final NumberSetting range = add(new NumberSetting("Range", 80, 10, 200, 1));
    private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    public Arrows() {
        super("Arrows", "Стрілки навколо прицілу в бік гравців", Category.HUD);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null || mc.world == null) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float cx = NVGRenderer.screenW() / 2f, cy = NVGRenderer.screenH() / 2f;
        float R = radius.getFloat() * S;
        int acc = accent.getValue() | 0xFF000000;

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive() || le instanceof ArmorStandEntity) continue;
            if (!(le instanceof PlayerEntity) && !mobs.isEnabled()) continue;
            float dist = mc.player.distanceTo(le);
            if (dist > range.getValue()) continue;

            double dx = le.getX() - mc.player.getX(), dz = le.getZ() - mc.player.getZ();
            double rel = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYaw();
            rel = ((rel % 360) + 540) % 360 - 180;
            double rad = Math.toRadians(rel);

            float dirx = (float) Math.sin(rad), diry = (float) -Math.cos(rad);
            float px = -diry, py = dirx; // перпендикуляр
            float ax = cx + dirx * R, ay = cy + diry * R;
            float s = 11f * S * size.getFloat();

            int col = Render2DUtil.lerpColor(0xFFFF4D4D, acc, Math.min(1f, dist / range.getFloat()));
            NVGRenderer.alpha(master);
            NVGRenderer.additive(true);
            NVGRenderer.radialGlow(ax, ay, s * 2.6f, Render2DUtil.withAlpha(col, 0.28f));
            NVGRenderer.additive(false);

            NVGRenderer.pathBegin();
            NVGRenderer.pathMove(ax + dirx * s * 1.2f, ay + diry * s * 1.2f);
            NVGRenderer.pathLine(ax - dirx * s * 0.6f + px * s * 0.85f, ay - diry * s * 0.6f + py * s * 0.85f);
            NVGRenderer.pathLine(ax - dirx * s * 0.2f, ay - diry * s * 0.2f);
            NVGRenderer.pathLine(ax - dirx * s * 0.6f - px * s * 0.85f, ay - diry * s * 0.6f - py * s * 0.85f);
            NVGRenderer.pathClose();
            NVGRenderer.pathFill(Render2DUtil.withAlpha(col, 0.95f));
        }
        NVGRenderer.alpha(1f);
    }
}