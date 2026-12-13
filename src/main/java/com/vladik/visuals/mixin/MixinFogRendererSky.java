package com.vladik.visuals.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class MixinFogRendererSky {
    @Inject(
            method = "applyFog",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onApplyFog(Camera camera, int fogType, RenderTickCounter tickCounter, float viewDistance, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
        // Custom fog rendering logic can be added here
    }
}
