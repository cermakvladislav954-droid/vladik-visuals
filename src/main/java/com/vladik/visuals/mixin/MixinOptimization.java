package com.vladik.visuals.mixin;

import com.vladik.visuals.module.impl.misc.Optimization;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Optimization mixin for particle limit.
 */
@Mixin(ParticleManager.class)
public class MixinOptimization {

    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onAddParticleLimit(ParticleEffect parameters, double x, double y, double z,
                                    double velocityX, double velocityY, double velocityZ,
                                    CallbackInfoReturnable<Particle> cir) {
        // Check disable particles first
        if (Optimization.isDisableParticlesActive()) {
            cir.setReturnValue(null);
            return;
        }

        // Check particle limit
        int maxParticles = Optimization.getMaxParticles();
        if (maxParticles < Integer.MAX_VALUE) {
            ParticleManager self = (ParticleManager) (Object) this;
            try {
                Field field = ParticleManager.class.getDeclaredField("particles");
                field.setAccessible(true);
                @SuppressWarnings("unchecked")
                List<Particle> particles = (List<Particle>) field.get(self);
                if (particles != null && particles.size() >= maxParticles) {
                    cir.setReturnValue(null);
                }
            } catch (Exception ignored) {}
        }
    }
}