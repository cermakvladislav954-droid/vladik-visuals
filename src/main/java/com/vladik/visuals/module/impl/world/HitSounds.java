package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;

import java.util.Random;

public class HitSounds extends Module {
    private static final String SOUND_NAMESPACE = "vladikvisuals";
    private static final String SOUND_PREFIX = "hit.";
    private static final int MAX_SOUNDS = 5;

    // Settings
    private final ModeSetting mode = add(new ModeSetting("Mode", "Random",
            "Random", "Sequential", "Single", "Sound 1", "Sound 2", "Sound 3", "Sound 4", "Sound 5"));
    private final NumberSetting volume = add(new NumberSetting("Volume", 1.0, 0.0, 2.0, 0.05));
    private final NumberSetting pitch = add(new NumberSetting("Pitch", 1.0, 0.5, 2.0, 0.05));
    private final NumberSetting pitchVariation = add(new NumberSetting("Pitch Variation", 0.1, 0.0, 0.5, 0.01));
    private final BooleanSetting onlyPlayers = add(new BooleanSetting("Only Players", false));
    private final BooleanSetting onlyLiving = add(new BooleanSetting("Only Living Entities", true));
    private final BooleanSetting playOnCrit = add(new BooleanSetting("Play on Crit Only", false));
    private final BooleanSetting playOnBlockHit = add(new BooleanSetting("Play on Block Hit", false));
    private final NumberSetting blockHitCooldown = add(new NumberSetting("Block Hit Cooldown (ms)", 200, 0, 2000, 50));

    // State
    private final Random random = new Random();
    private int sequentialIndex = 0;
    private long lastBlockHit = 0;

    public HitSounds() {
        super("Hit Sounds", "Відтворює звуки з папки hit/ при ударі по сутностях/блоках (1.ogg - 5.ogg)", Category.WORLD);
        setEnabled(true);

        // Register entity attack callback
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (isEnabled() && player == mc.player && isValidTarget(entity)) {
                if (shouldPlayOnCrit()) {
                    playHitSound();
                }
            }
            return ActionResult.PASS;
        });

        // Register block hit callback (left-click on block)
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (isEnabled() && playOnBlockHit.isEnabled() && player == mc.player) {
                long now = System.currentTimeMillis();
                if (now - lastBlockHit >= blockHitCooldown.getInt()) {
                    if (hitResult.getType() == HitResult.Type.BLOCK) {
                        lastBlockHit = now;
                        playHitSound();
                    }
                }
            }
            return ActionResult.PASS;
        });
    }

    private boolean isValidTarget(Entity target) {
        if (target == null) return false;

        // Only players
        if (onlyPlayers.isEnabled()) {
            return target instanceof PlayerEntity;
        }

        // Only living entities
        if (onlyLiving.isEnabled()) {
            return target instanceof LivingEntity;
        }

        return true;
    }

    private boolean shouldPlayOnCrit() {
        if (!playOnCrit.isEnabled()) return true;
        // Crit condition: player is falling (not on ground, not gliding with elytra)
        return mc.player != null && mc.player.fallDistance > 0f && !mc.player.isOnGround() && !mc.player.isGliding();
    }

    private void playHitSound() {
        if (mc.player == null || mc.world == null) return;

        int soundIndex = getNextSoundIndex();
        if (soundIndex < 1 || soundIndex > MAX_SOUNDS) return;

        // Create sound event identifier: vladik-visuals:hit.1, vladik-visuals:hit.2, etc.
        Identifier soundId = Identifier.of(SOUND_NAMESPACE, SOUND_PREFIX + soundIndex);
        SoundEvent soundEvent = SoundEvent.of(soundId);

        // Calculate pitch with variation
        float basePitch = pitch.getFloat();
        float variation = pitchVariation.getFloat();
        float finalPitch = basePitch + (random.nextFloat() - 0.5f) * 2f * variation;

        // Play sound at player position using the simpler API
        mc.player.playSound(soundEvent, volume.getFloat(), finalPitch);
    }

    private int getNextSoundIndex() {
        return switch (mode.getValue()) {
            case "Random" -> random.nextInt(MAX_SOUNDS) + 1;
            case "Sequential" -> {
                sequentialIndex++;
                if (sequentialIndex > MAX_SOUNDS) sequentialIndex = 1;
                yield sequentialIndex;
            }
            case "Single" -> 1; // Always play sound 1
            case "Sound 1" -> 1;
            case "Sound 2" -> 2;
            case "Sound 3" -> 3;
            case "Sound 4" -> 4;
            case "Sound 5" -> 5;
            default -> random.nextInt(MAX_SOUNDS) + 1;
        };
    }

    /** Reset sequential counter */
    public void resetSequential() {
        sequentialIndex = 0;
    }
}