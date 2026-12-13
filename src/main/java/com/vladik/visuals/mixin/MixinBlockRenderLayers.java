package com.vladik.visuals.mixin;

import com.vladik.visuals.module.impl.misc.Optimization;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BlockRenderLayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockRenderLayers.class)
public class MixinBlockRenderLayers {
    @Inject(
            method = "getBlockLayer",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void onGetBlockLayer(BlockState state, CallbackInfoReturnable<BlockRenderLayer> cir) {
        if (Optimization.isDisableFancyGraphicsActive() && state.getBlock() instanceof LeavesBlock) {
            cir.setReturnValue(BlockRenderLayer.CUTOUT);
        }
    }
}