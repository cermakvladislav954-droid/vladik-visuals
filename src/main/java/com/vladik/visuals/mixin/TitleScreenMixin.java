package com.vladik.visuals.mixin;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.gui.AltManagerScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    static {
        VladikVisuals.LOGGER.info("[TitleScreenMixin] Mixin class loaded");
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void onInitHead(CallbackInfo ci) {
        VladikVisuals.LOGGER.info("[TitleScreenMixin] init() called (HEAD)");
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void onInitTail(CallbackInfo ci) {
        TitleScreen screen = (TitleScreen) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        VladikVisuals.LOGGER.info("[TitleScreenMixin] init() called (TAIL), adding Alt Manager button");

        int buttonWidth = 200;
        int buttonHeight = 20;
        int centerX = screen.width / 2 - buttonWidth / 2;
        int buttonY = screen.height / 4 + 48 * 4;

        ButtonWidget altManagerButton = ButtonWidget.builder(
            Text.literal("Alt Manager"),
            btn -> {
                if (client.player == null) {
                    client.setScreen(new AltManagerScreen(VladikVisuals.getInstance().getModuleManager()));
                }
            }
        ).dimensions(centerX, buttonY, buttonWidth, buttonHeight).build();

        try {
            Method method = TitleScreen.class.getSuperclass().getDeclaredMethod("addDrawableChild", net.minecraft.client.gui.Element.class);
            method.setAccessible(true);
            method.invoke(screen, altManagerButton);
            VladikVisuals.LOGGER.info("[TitleScreenMixin] Alt Manager button added successfully");
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[TitleScreenMixin] Failed to add Alt Manager button", e);
        }
    }
}