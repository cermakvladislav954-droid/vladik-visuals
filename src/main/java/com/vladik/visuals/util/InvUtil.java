package com.vladik.visuals.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

import java.util.function.Predicate;

public final class InvUtil {
    private InvUtil() {}

    /** Знаходить слот у вікні інвентаря гравця (хотбар = 36..44, основний = 9..35). -1 якщо немає. */
    public static int findSlot(Predicate<ItemStack> test) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && test.test(s)) return i < 9 ? 36 + i : i;
        }
        return -1;
    }

    public static void click(int slot, int button, SlotActionType type) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.interactionManager == null) return;
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, button, type, mc.player);
    }
}