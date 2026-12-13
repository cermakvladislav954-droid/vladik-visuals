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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class WorldParticles extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "3D Neon", "3D Neon", "Snowflakes"));
    private final NumberSetting count = add(new NumberSetting("Count", 150, 10, 500, 10));
    private final NumberSetting size = add(new NumberSetting("Size", 3.0, 0.5, 10.0, 0.5));
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.02, 0.005, 0.1, 0.005));
    private final NumberSetting range = add(new NumberSetting("Range", 64.0, 16.0, 128.0, 4.0));
    private final BooleanSetting rainbow = add(new BooleanSetting("Rainbow", true));
    private final ColorSetting color = add(new ColorSetting("Color", Theme.accent2()));

    private final Random random = Random.create();
    private final List<Particle> particles = new ArrayList<>();
    private final float[] tmp = new float[3];

    public WorldParticles() {
        super("WorldParticles", "Красивi парцiклi у свiтi (3D неон або снiжинки)", Category.WORLD);
    }

    @Override
    protected void onEnable() {
        particles.clear();
    }

    @Override
    protected void onDisable() {
        particles.clear();
    }

    @Override
    public void onTick() {
        if (mc.world == null || mc.player == null) return;

        Vec3d playerPos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        int activeCount = count.getInt();
        float particleSpeed = speed.getFloat();
        double spawnRange = range.getValue();
        String modeStr = mode.getValue();

        // Spawn new particles if needed
        while (particles.size() < activeCount) {
            particles.add(spawnParticle(playerPos, spawnRange, modeStr));
        }

        // Remove excess particles
        while (particles.size() > activeCount) {
            particles.remove(particles.size() - 1);
        }

        // Update particles
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.update(particleSpeed, modeStr);

            // Check bounds - respawn if too far
            double dx = p.x - playerPos.x;
            double dy = p.y - playerPos.y;
            double dz = p.z - playerPos.z;
            if (dx * dx + dy * dy + dz * dz > spawnRange * spawnRange) {
                // Respawn at new position
                Particle newP = spawnParticle(playerPos, spawnRange, modeStr);
                p.x = newP.x;
                p.y = newP.y;
                p.z = newP.z;
                p.vx = newP.vx;
                p.vy = newP.vy;
                p.vz = newP.vz;
                p.rotation = newP.rotation;
                p.rotationSpeed = newP.rotationSpeed;
                p.scale = newP.scale;
                p.hue = newP.hue;
            }
        }
    }

    private Particle spawnParticle(Vec3d center, double range, String modeStr) {
        Particle p = new Particle();
        double angle = random.nextDouble() * Math.PI * 2;
        double radius = random.nextDouble() * range;
        double height = (random.nextDouble() - 0.5) * range * 0.8;

        p.x = center.x + Math.cos(angle) * radius;
        p.y = center.y + height + range * 0.3;
        p.z = center.z + Math.sin(angle) * radius;

        if (modeStr.equals("Snowflakes")) {
            // Slow fall with slight drift
            p.vx = (random.nextDouble() - 0.5) * 0.01;
            p.vy = -0.01 - random.nextDouble() * 0.02;
            p.vz = (random.nextDouble() - 0.5) * 0.01;
            p.rotationSpeed = (random.nextDouble() - 0.5) * 0.01;
            p.scale = 0.5f + random.nextFloat() * 0.5f;
        } else {
            // 3D Neon - slow orbital drift
            double orbitAngle = random.nextDouble() * Math.PI * 2;
            double orbitSpeed = 0.002 + random.nextDouble() * 0.005;
            p.vx = Math.cos(orbitAngle) * orbitSpeed;
            p.vy = (random.nextDouble() - 0.5) * 0.005;
            p.vz = Math.sin(orbitAngle) * orbitSpeed;
            p.rotationSpeed = (random.nextDouble() - 0.5) * 0.02;
            p.scale = 0.8f + random.nextFloat() * 0.4f;
        }

        p.rotation = random.nextDouble() * Math.PI * 2;
        p.hue = random.nextFloat();
        return p;
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (particles.isEmpty() || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        String modeStr = mode.getValue();
        float baseSize = size.getFloat();
        boolean rainbowMode = rainbow.isEnabled();

        NVGRenderer.additive(true);

        for (Particle p : particles) {
            // Project 3D world position to 2D screen (with occlusion culling)
            if (!Projector.projectVisible(p.x, p.y, p.z, tmp)) continue;

            float screenX = tmp[0];
            float screenY = tmp[1];
            float pixelScale = tmp[2]; // pixels per block at this distance

            // Calculate particle size on screen
            float particleSize = baseSize * p.scale * pixelScale * 0.01f * S;
            particleSize = Math.max(1.0f * S, Math.min(particleSize, 30f * S));

            // Get color
            int color;
            if (rainbowMode) {
                float hue = (p.hue + p.life * 0.001f) % 1.0f;
                color = Color.HSBtoRGB(hue, 0.8f, 1.0f) | 0xFF000000;
            } else if (modeStr.equals("Snowflakes")) {
                color = this.color.getValue() | 0xFF000000;
            } else {
                color = this.color.getValue() | 0xFF000000;
            }

            // Apply fade based on life
            float alpha = 0.9f * master;

            if (modeStr.equals("Snowflakes")) {
                // Render snowflake - small cross shape
                renderSnowflake(screenX, screenY, particleSize, color, alpha, p.rotation);
            } else {
                // Render 3D Neon - glowing orb with cross
                renderNeonParticle(screenX, screenY, particleSize, color, alpha, p.rotation);
            }
        }

        NVGRenderer.additive(false);
    }

    private void renderNeonParticle(float x, float y, float size, int color, float alpha, double rotation) {
        // Outer glow
        NVGRenderer.radialGlow(x, y, size * 3.5f, Render2DUtil.withAlpha(color, 0.25f * alpha));
        NVGRenderer.radialGlow(x, y, size * 2.0f, Render2DUtil.withAlpha(color, 0.4f * alpha));

        // Core cross shape (rotating)
        int white = Render2DUtil.withAlpha(Render2DUtil.lerpColor(color, 0xFFFFFFFF, 0.6f), alpha);
        float len = size * 3.0f;
        float wd = Math.max(1f * NVGRenderer.scale(), size * 0.3f);

        for (int j = 0; j < 2; j++) {
            double ang = rotation + j * Math.PI / 2;
            float dx = (float) Math.cos(ang) * len;
            float dy = (float) Math.sin(ang) * len;
            NVGRenderer.line(x - dx, y - dy, x + dx, y + dy, wd, white);
        }

        // Bright center
        NVGRenderer.circle(x, y, size * 0.5f, Render2DUtil.withAlpha(0xFFFFFFFF, 0.9f * alpha));
    }

    private void renderSnowflake(float x, float y, float size, int color, float alpha, double rotation) {
        // Snowflake - 6-branch crystal
        int col = Render2DUtil.withAlpha(color, alpha);
        int bright = Render2DUtil.withAlpha(0xFFFFFFFF, alpha * 0.8f);
        float len = size * 2.0f;
        float wd = Math.max(1f * NVGRenderer.scale(), size * 0.15f);

        // 6 branches
        for (int i = 0; i < 6; i++) {
            double ang = rotation + i * Math.PI / 3;
            float dx = (float) Math.cos(ang) * len;
            float dy = (float) Math.sin(ang) * len;
            NVGRenderer.line(x, y, x + dx, y + dy, wd, col);

            // Side branches
            float midX = x + dx * 0.5f;
            float midY = y + dy * 0.5f;
            float sideLen = len * 0.35f;
            for (int s = -1; s <= 1; s += 2) {
                double sang = ang + s * Math.PI / 6;
                float sdx = (float) Math.cos(sang) * sideLen;
                float sdy = (float) Math.sin(sang) * sideLen;
                NVGRenderer.line(midX, midY, midX + sdx, midY + sdy, wd * 0.7f, col);
            }
        }

        // Center dot
        NVGRenderer.circle(x, y, size * 0.25f, bright);
    }

    private static class Particle {
        double x, y, z;
        double vx, vy, vz;
        double rotation = 0;
        double rotationSpeed = 0;
        float scale = 1.0f;
        float hue = 0;
        float life = 0;

        void update(float speed, String mode) {
            x += vx;
            y += vy;
            z += vz;
            rotation += rotationSpeed;
            life += 1.0f / 20.0f; // 20 ticks per second
        }
    }
}