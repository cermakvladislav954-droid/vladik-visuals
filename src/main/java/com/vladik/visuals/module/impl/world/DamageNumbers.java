package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class DamageNumbers extends Module {
    private static final class Pop {
        double x, y, z;
        String text;
        int color;
        long born;
        float drift;
    }

    private final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 2.5, 0.1));
    private final NumberSetting life = add(new NumberSetting("Life (s)", 1.1, 0.5, 3.0, 0.1));
    private final NumberSetting range = add(new NumberSetting("Range", 40, 10, 100, 1));
    private final BooleanSetting self = add(new BooleanSetting("Show self", false));
    private final BooleanSetting heal = add(new BooleanSetting("Show healing", false));

    private final Map<Integer, Float> last = new HashMap<>();
    private final List<Pop> pops = new ArrayList<>();
    private final float[] a = new float[3];

    public DamageNumbers() {
        super("DamageNumbers", "Числа шкоди, що злітають над ціллю", Category.WORLD);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le)) continue;
            if (le == mc.player && !self.isEnabled()) continue;
            if (mc.player.distanceTo(le) > range.getValue()) continue;

            float hp = le.getHealth();
            Float prev = last.put(le.getId(), hp);
            if (prev == null) continue;
            float d = prev - hp;
            if (d > 0.05f) spawn(le, d, false);
            else if (heal.isEnabled() && d < -0.05f) spawn(le, -d, true);
        }
        last.keySet().removeIf(id -> mc.world.getEntityById(id) == null);
    }

    private void spawn(LivingEntity le, float amount, boolean healing) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Pop p = new Pop();
        p.x = le.getX() + (r.nextDouble() - 0.5) * 0.5;
        p.y = le.getY() + le.getHeight() * 0.9;
        p.z = le.getZ() + (r.nextDouble() - 0.5) * 0.5;
        p.text = (healing ? "+" : "-") + (Math.abs(amount - Math.round(amount)) < 0.05
                ? String.valueOf(Math.round(amount)) : String.format("%.1f", amount));
        p.color = healing ? 0xFF4ADE80 : (amount >= 8 ? 0xFFFF7A45 : (amount >= 4 ? 0xFFFFD166 : 0xFFFFFFFF));
        p.born = System.currentTimeMillis();
        p.drift = (float) ((r.nextDouble() - 0.5) * 0.5);
        pops.add(p);
        if (pops.size() > 40) pops.remove(0);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (pops.isEmpty() || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        long now = System.currentTimeMillis();
        float lifeMs = life.getFloat() * 1000f;

        pops.removeIf(p -> now - p.born > lifeMs);
        for (Pop p : pops) {
            float age = (now - p.born) / lifeMs;
            float e = AnimationUtil.easeOutCubic(age);
            if (!Projector.project(p.x + p.drift * e, p.y + 0.9 * e, p.z, a)) continue;

            float scale = 0.6f + 0.4f * Math.min(1f, age * 6f);
            float distScale = Math.max(0.5f, Math.min(1.6f, a[2] / 400f));
            float fs = 20f * S * size.getFloat() * scale * distScale;
            float al = (float) Math.pow(1f - age, 0.8) * master;

            NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, fs, p.text, a[0] + 1.5f * S, a[1] + 1.5f * S,
                    Render2DUtil.withAlpha(0xFF000000, 0.55f * al));
            NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, fs, p.text, a[0], a[1], Render2DUtil.withAlpha(p.color, al));
        }
    }
}