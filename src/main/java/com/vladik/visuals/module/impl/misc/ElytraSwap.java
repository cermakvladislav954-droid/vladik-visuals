package com.vladik.visuals.module.impl.misc;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.notification.NotificationManager;
import com.vladik.visuals.util.InvUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;

public class ElytraSwap extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 1, 0, 10, 1));
    private final BooleanSetting notify = add(new BooleanSetting("Notification", true));

    private int pendingTicks = -1;

    public ElytraSwap() {
        super("ElytraSwap", "Нагрудник <-> елітра по клавіші", Category.MISC);
    }

    @Override
    public void onKeyPress() {
        if (!isEnabled() || pendingTicks >= 0) return;
        pendingTicks = delay.getInt();
    }

    @Override
    public void onTick() {
        if (pendingTicks < 0) return;
        if (pendingTicks-- > 0) return;
        pendingTicks = -1;
        perform();
    }

    private static boolean isChestplate(ItemStack s) {
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith("_chestplate");
    }

    private void perform() {
        if (mc.player == null || mc.interactionManager == null) return;
        boolean wearingElytra = mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);

        int slot = wearingElytra
                ? InvUtil.findSlot(ElytraSwap::isChestplate)
                : InvUtil.findSlot(s -> s.isOf(Items.ELYTRA));

        if (slot < 0) {
            say(wearingElytra ? "Chestplate not found" : "Elytra not found", false);
            return;
        }
        // слот 6 = нагрудник у вікні інвентаря гравця: підняти -> покласти -> повернути
        InvUtil.click(slot, 0, SlotActionType.PICKUP);
        InvUtil.click(6, 0, SlotActionType.PICKUP);
        InvUtil.click(slot, 0, SlotActionType.PICKUP);
        say(wearingElytra ? "Chestplate equipped" : "Elytra equipped", true);
    }

    private void say(String text, boolean ok) {
        if (!notify.isEnabled()) return;
        NotificationManager.push(getName(), text,
                ok ? NotificationManager.Type.ENABLED : NotificationManager.Type.DISABLED);
    }
}