package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class HitParticles extends Module {
    private static final class Particle {
        double x, y, z, vx, vy, vz;
        float life, age, size, rot, rotSpeed;
        int color;
        boolean star;
    }

    private final NumberSetting count = add(new NumberSetting("Count", 22, 4, 80, 1));
    private final NumberSetting speed = add(new NumberSetting("Speed", 3.2, 0.5, 8.0, 0.1));
    private final NumberSetting size = add(new NumberSetting("Size", 4.0, 1.0, 12.0, 0.5));
    private final NumberSetting life = add(new NumberSetting("Life (s)", 0.9, 0.3, 2.0, 0.1));
    private final NumberSetting gravity = add(new NumberSetting("Gravity", 5.0, 0.0, 14.0, 0.5));
    private final ModeSetting shape = add(new ModeSetting("Shape", "Mixed", "Mixed", "Orbs", "Sparks"));
    private final BooleanSetting rainbow = add(new BooleanSetting("Rainbow", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final List<Particle> particles = new ArrayList<>();
    private final float[] tmp = new float[3];

    public HitParticles() {
        super("HitParticles", "Власні світні частинки при ударі", Category.WORLD);
        setEnabled(true);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (isEnabled() && player == mc.player && entity instanceof LivingEntity) spawn(entity);
            return ActionResult.PASS;
        });
    }

    private void spawn(Entity target) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double cx = target.getX(), cy = target.getY() + target.getHeight() * 0.55, cz = target.getZ();
        double ax = 0, az = 0;
        if (mc.player != null) {
            ax = target.getX() - mc.player.getX();
            az = target.getZ() - mc.player.getZ();
            double l = Math.sqrt(ax * ax + az * az);
            if (l > 1e-4) { ax /= l; az /= l; }
        }
        int acc = accent.getValue() | 0xFF000000;
        int n = count.getInt();

        for (int i = 0; i < n && particles.size() < 500; i++) {
            double th = r.nextDouble() * Math.PI * 2, ph = Math.acos(2 * r.nextDouble() - 1);
            double sp = speed.getValue() * (0.35 + 0.65 * r.nextDouble());
            Particle p = new Particle();
            p.x = cx + r.nextGaussian() * 0.1;
            p.y = cy + r.nextGaussian() * 0.12;
            p.z = cz + r.nextGaussian() * 0.1;
            p.vx = Math.sin(ph) * Math.cos(th) * sp + ax * sp * 0.4;
            p.vy = Math.cos(ph) * sp * 0.6 + sp * 0.5;
            p.vz = Math.sin(ph) * Math.sin(th) * sp + az * sp * 0.4;
            p.life = life.getFloat() * (0.6f + 0.4f * (float) r.nextDouble());
            p.size = 0.6f + 0.8f * (float) r.nextDouble();
            p.rot = (float) (r.nextDouble() * Math.PI);
            p.rotSpeed = (float) ((r.nextDouble() - 0.5) * 6.0);
            if (rainbow.isEnabled()) {
                p.color = Color.HSBtoRGB((float) r.nextDouble(), 0.55f, 1f) | 0xFF000000;
            } else {
                p.color = Render2DUtil.lerpColor(acc, Theme.accent2(), (float) r.nextDouble());
            }
            p.star = shape.is("Sparks") || (shape.is("Mixed") && r.nextInt(3) == 0);
            particles.add(p);
        }
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (particles.isEmpty() || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float dt = AnimationUtil.dt();
        float grav = gravity.getFloat();
        double drag = Math.exp(-2.0 * dt);

        NVGRenderer.additive(true);
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.age += dt;
            if (p.age >= p.life) { it.remove(); continue; }

            p.vy -= grav * dt;
            p.vx *= drag; p.vy *= drag; p.vz *= drag;
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt;
            p.rot += p.rotSpeed * dt;

            if (!Projector.project(p.x, p.y, p.z, tmp)) continue;
            float k = 1f - p.age / p.life;
            float a = (float) Math.pow(k, 1.4) * master;
            float rad = size.getFloat() * 0.01f * p.size * tmp[2] * (0.4f + 0.6f * k);
            rad = Math.max(1.4f * S, Math.min(rad, 40f * S));

            NVGRenderer.radialGlow(tmp[0], tmp[1], rad * 3.4f, Render2DUtil.withAlpha(p.color, 0.5f * a));
            if (p.star) {
                int white = Render2DUtil.withAlpha(Render2DUtil.lerpColor(p.color, 0xFFFFFFFF, 0.6f), a);
                float len = rad * 3.2f, wd = Math.max(1f, rad * 0.35f);
                for (int j = 0; j < 2; j++) {
                    double ang = p.rot + j * Math.PI / 2;
                    float dx = (float) Math.cos(ang) * len, dy = (float) Math.sin(ang) * len;
                    NVGRenderer.line(tmp[0] - dx, tmp[1] - dy, tmp[0] + dx, tmp[1] + dy, wd, white);
                }
            }
            NVGRenderer.circle(tmp[0], tmp[1], rad * 0.55f, Render2DUtil.withAlpha(0xFFFFFFFF, 0.9f * a));
        }
        NVGRenderer.additive(false);
    }
}