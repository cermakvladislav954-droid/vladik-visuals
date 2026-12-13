package com.vladik.visuals.mixin;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.ModuleManager;
import com.vladik.visuals.module.impl.player.CustomHand;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Shadow
    protected abstract void applyEquipOffset(MatrixStack matrices, Arm arm, float equipProgress);

    @Shadow
    protected abstract void applySwingOffset(MatrixStack matrices, Arm arm, float swingProgress);

    @Shadow
    protected abstract void swingArm(float swingProgress, MatrixStack matrices, int armX, Arm arm);

    private static CustomHand getActive() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return null;

        VladikVisuals app = VladikVisuals.getInstance();
        if (app == null) return null;

        ModuleManager mm = app.getModuleManager();
        if (mm == null) return null;

        for (Module m : mm.getModules()) {
            if (m instanceof CustomHand ch && ch.isEnabled()) {
                return ch;
            }
        }
        return null;
    }

    private static void applyEquipBase(MatrixStack matrices, Arm arm) {
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
        matrices.translate(side * 0.56F, -0.52F, -0.72F);
    }

    private static void applyModeAnimation(MatrixStack matrices, Arm arm, float swingProgress, CustomHand mod) {
        float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
        float anim = (float) Math.sin((double) swingProgress * Math.PI);
        float side = arm == Arm.LEFT ? -1.0F : 1.0F;
        float strength = MathHelper.clamp(mod.swingStrength.getFloat(), 20.0F, 75.0F);

        switch (mod.swingMode.getValue()) {
            case "Mode 1" -> {
                applyEquipBase(matrices, arm);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (45.0F + anim * -20.0F)));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * g * -20.0F));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -80.0F));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -45.0F));
            }
            case "Mode 2" -> {
                applyEquipBase(matrices, arm);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(50.0F));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -60.0F));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (110.0F + strength * g)));
            }
            case "Mode 3" -> {
                applyEquipBase(matrices, arm);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(50.0F));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (-30.0F * (1.0F - g) - 30.0F + (strength - 20.0F) * g)));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 110.0F));
            }
            case "Mode 4" -> {
                applyEquipBase(matrices, arm);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 90.0F));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -30.0F));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90.0F - strength * anim + 10.0F));
            }
            case "Mode 5" -> {
                applyEquipBase(matrices, arm);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swingProgress * -360.0F));
            }
        }
    }

    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void vladik$positionAfterPush(
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            MatrixStack matrices,
            OrderedRenderCommandQueue queue,
            int light,
            CallbackInfo ci
    ) {
        if (stack.isEmpty() || matrices == null) return;
        CustomHand mod = getActive();
        if (mod == null) return;

        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean isRight = arm == Arm.RIGHT;
        float sign = isRight ? 1.0f : -1.0f;

        float x = (isRight ? mod.rightX.getFloat() : mod.leftX.getFloat()) / 100.0f;
        float y = (isRight ? mod.rightY.getFloat() : mod.leftY.getFloat()) / 100.0f;
        float z = (isRight ? mod.rightZ.getFloat() : mod.leftZ.getFloat()) / 100.0f;

        matrices.translate(x * sign, y, z);
    }

    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
                    shift = At.Shift.BEFORE
            ),
            require = 0
    )
    private void vladik$scaleBeforeRenderItem(
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            MatrixStack matrices,
            OrderedRenderCommandQueue queue,
            int light,
            CallbackInfo ci
    ) {
        if (matrices == null) return;
        CustomHand mod = getActive();
        if (mod == null) return;

        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean isRight = arm == Arm.RIGHT;
        float scale = isRight ? mod.rightScale.getFloat() : mod.leftScale.getFloat();

        if (scale != 1.0f) {
            matrices.scale(scale, scale, scale);
        }

        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(mod.rotPitch.getFloat()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(mod.rotYaw.getFloat()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(mod.rotRoll.getFloat()));
    }

    @Redirect(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V"
            ),
            require = 0
    )
    private void vladik$skipEquipOffsetOnCustomSwing(
            HeldItemRenderer instance,
            MatrixStack matrices,
            Arm arm,
            float equipProgress
    ) {
        CustomHand mod = getActive();
        if (arm == Arm.RIGHT && mod != null && mod.customSwing.isEnabled() && !mod.noSwing.isEnabled()) {
            return;
        }
        applyEquipOffset(matrices, arm, equipProgress);
    }

    @Redirect(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;swingArm(FLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V"
            ),
            require = 0
    )
    private void vladik$redirectSwingArm(
            HeldItemRenderer instance,
            float swingProgress,
            MatrixStack matrices,
            int armX,
            Arm arm
    ) {
        CustomHand mod = getActive();
        if (arm == Arm.RIGHT && mod != null && mod.customSwing.isEnabled() && !mod.noSwing.isEnabled()) {
            applyModeAnimation(matrices, arm, swingProgress, mod);
            return;
        }
        swingArm(swingProgress, matrices, armX, arm);
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true, require = 0)
    private void vladik$disableSwing(float swingProgress, MatrixStack matrices, int armX, Arm arm, CallbackInfo ci) {
        CustomHand mod = getActive();
        if (mod == null || !mod.noSwing.isEnabled()) return;
        ci.cancel();
        applySwingOffset(matrices, arm, swingProgress);
    }
}