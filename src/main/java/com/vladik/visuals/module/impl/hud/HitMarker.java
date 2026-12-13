package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;

public class HitMarker extends Module {
    private final NumberSetting size = add(new NumberSetting("Size", 10, 4, 30, 1));
    private final NumberSetting gap = add(new NumberSetting("Gap", 6, 2, 20, 1));
    private final NumberSetting duration = add(new NumberSetting("Duration (s)", 0.35, 0.15, 1.0, 0.05));
    private final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFFFF));

    private long lastHit;

    public HitMarker() {
        super("HitMarker", "Хрестик у прицілі при влучанні", Category.HUD);
        setEnabled(true);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (isEnabled() && player == mc.player && entity instanceof LivingEntity) {
                lastHit = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        float t = (System.currentTimeMillis() - lastHit) / (duration.getFloat() * 1000f);
        if (t >= 1f || lastHit == 0) return;
        float S = NVGRenderer.scale();
        float cx = NVGRenderer.screenW() / 2f, cy = NVGRenderer.screenH() / 2f;
        float e = AnimationUtil.easeOutCubic(t);
        float al = (1f - t) * (float) toggleAnimation.get();
        int col = color.getValue() | 0xFF000000;

        float start = gap.getFloat() * S + e * 6f * S;
        float len = size.getFloat() * S * (1f - 0.3f * t);
        float k = 0.7071f;
        for (int i = 0; i < 4; i++) {
            float dx = (i & 1) == 0 ? -k : k, dy = (i & 2) == 0 ? -k : k;
            float x1 = cx + dx * start, y1 = cy + dy * start, x2 = cx + dx * (start + len), y2 = cy + dy * (start + len);
            NVGRenderer.line(x1, y1, x2, y2, 4f * S, Render2DUtil.withAlpha(0xFF000000, 0.35f * al));
            NVGRenderer.line(x1, y1, x2, y2, 2.2f * S, Render2DUtil.withAlpha(col, al));
        }
    }
}