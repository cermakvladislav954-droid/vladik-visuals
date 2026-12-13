package com.vladik.visuals.mixin;

import com.vladik.visuals.module.impl.misc.Optimization;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticlesMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherRendering.class)
public class MixinWeatherRendering {
    @Inject(
            method = "addParticlesAndSound",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onAddParticlesAndSound(ClientWorld world, Camera camera, int radius, ParticlesMode mode, int seed, CallbackInfo ci) {
        if (Optimization.isDisableRainActive()) {
            ci.cancel();
        }
    }
}