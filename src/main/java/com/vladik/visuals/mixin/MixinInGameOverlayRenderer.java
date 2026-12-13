package com.vladik.visuals.mixin;

import com.vladik.visuals.module.impl.player.LowFire;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(InGameOverlayRenderer.class)
public class MixinInGameOverlayRenderer {

    /** Перед перевіркою isOnFire() зсуваємо матрицю вниз: вогонь малюється нижче. */
    @ModifyVariable(
            method = "renderOverlays",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isOnFire()Z"),
            ordinal = 0,
            require = 0
    )
    private MatrixStack vladik$lowerFire(MatrixStack stack) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (LowFire.active && mc.player != null && mc.player.isOnFire()) {
            stack.translate(0.0f, -LowFire.offset, 0.0f);
        }
        return stack;
    }
}