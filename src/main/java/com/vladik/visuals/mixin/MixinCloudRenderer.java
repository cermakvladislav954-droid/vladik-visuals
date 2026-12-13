package com.vladik.visuals.mixin;

import com.vladik.visuals.module.impl.misc.Optimization;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.CloudRenderer;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CloudRenderer.class)
public class MixinCloudRenderer {
    @Inject(
            method = "renderClouds",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onRenderClouds(int ticks, CloudRenderMode mode, float tickDelta, Vec3d cameraPos, long time, float delta, CallbackInfo ci) {
        if (Optimization.isDisableCloudsActive()) {
            ci.cancel();
        }
    }
}