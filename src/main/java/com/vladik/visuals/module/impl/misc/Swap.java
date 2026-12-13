package com.vladik.visuals.module.impl.misc;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.module.setting.StringSetting;
import com.vladik.visuals.notification.NotificationManager;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class Swap extends Module {
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final ModeSetting mode = add(new ModeSetting("Target", "Other Totem", "Other Totem", "Talisman / Item"));
    private final ModeSetting match = add(new ModeSetting("Talisman match", "Both", "Player head", "By name", "Both"));
    private final StringSetting names = add(new StringSetting("Name contains", "RICK PRIME SET,талисман,шар,talisman,sphere,ball", 128));
    private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 1, 0, 10, 1));
    private final BooleanSetting notify = add(new BooleanSetting("Notification", true));
    private final BooleanSetting warn = add(new BooleanSetting("Low HP warning", true));
    private final NumberSetting warnHp = add(new NumberSetting("Warn at HP", 8, 2, 20, 1));

    private int pendingTicks = -1;

    public Swap() {
        super("Swap", "Ліва рука: свап тотема на інший тотем або талісман/предмет", Category.MISC);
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

    private boolean matchesCustomName(ItemStack s) {
        if (s.isEmpty()) return false;
        String n = s.getName().getString().toLowerCase();
        for (String t : names.getValue().toLowerCase().split(",")) {
            t = t.trim();
            if (!t.isEmpty() && n.contains(t)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTalisman(ItemStack s) {
        if (s.isEmpty()) return false;
        boolean head = s.isOf(Items.PLAYER_HEAD);
        boolean byName = matchesCustomName(s);
        return switch (match.getValue()) {
            case "Player head" -> head;
            case "By name" -> byName;
            default -> head || byName;
        };
    }

    /**
     * Повертає індекс слота в playerScreenHandler (36..44 для хотбару 0..8, 9..35 для інвентарю)
     * або -1, якщо не знайдено.
     */
    private int findHandlerSlot(boolean wantOtherTotem) {
        if (mc.player == null) return -1;
        var inv = mc.player.getInventory();

        // Спочатку шукаємо в хотбарі (0..8) -> індекси в playerScreenHandler: 36..44
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty()) continue;
            if (wantOtherTotem) {
                if (st.isOf(Items.TOTEM_OF_UNDYING)) return 36 + i;
            } else {
                if (isTalisman(st)) return 36 + i;
            }
        }

        // Потім в основному інвентарі (9..35) -> індекси в playerScreenHandler: 9..35
        for (int i = 9; i < 36; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty()) continue;
            if (wantOtherTotem) {
                if (st.isOf(Items.TOTEM_OF_UNDYING)) return i;
            } else {
                if (isTalisman(st)) return i;
            }
        }

        return -1;
    }

    private void perform() {
        if (mc.player == null || mc.interactionManager == null) return;

        ItemStack offhand = mc.player.getOffHandStack();
        boolean offhandIsTotem = offhand.isOf(Items.TOTEM_OF_UNDYING);

        int slot;
        String label;

        if ("Other Totem".equals(mode.getValue())) {
            // Завжди шукаємо інший тотем (якщо в лівій руці вже тотем — беремо інший тотем з інвентарю/хотбару;
            // якщо в лівій руці не тотем — беремо тотем)
            slot = findHandlerSlot(true);
            label = "Totem swapped";
            if (slot < 0) {
                say("Totem not found", false);
                return;
            }
        } else {
            // Режим перемикання між тотемом і талісманом/предметом
            if (offhandIsTotem) {
                slot = findHandlerSlot(false);
                label = "Talisman / item in offhand";
                if (slot < 0) {
                    say("Talisman not found", false);
                    return;
                }
            } else {
                slot = findHandlerSlot(true);
                label = "Totem in offhand";
                if (slot < 0) {
                    say("Totem not found", false);
                    return;
                }
            }
        }

        mc.interactionManager.clickSlot(
                mc.player.playerScreenHandler.syncId,
                slot,
                40, // 40 = слот лівої руки (offhand) при SlotActionType.SWAP
                SlotActionType.SWAP,
                mc.player
        );
        say(label, true);
    }

    private void say(String text, boolean ok) {
        if (!notify.isEnabled()) return;
        NotificationManager.push(getName(), text,
                ok ? NotificationManager.Type.ENABLED : NotificationManager.Type.DISABLED);
    }

    // ---------- попередження про низьке HP ----------

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (!warn.isEnabled() || mc.player == null) return;
        if (mc.player.getHealth() > warnHp.getFloat()) return;
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;

        float a = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 6.0);

        String txt = "LOW HP  -  SWAP TO TOTEM";
        float fs = 16f * S, w = NVGRenderer.textWidth(BOLD, fs, txt) + 40f * S, h = 38f * S;
        float x = (NVGRenderer.screenW() - w) / 2f, y = NVGRenderer.screenH() / 2f - 120f * S;

        NVGRenderer.alpha(a);
        NVGRenderer.glow(x, y, w, h, h / 2f, 16f * S, Render2DUtil.withAlpha(0xFFFF3B55, 0.45f * pulse));
        NVGRenderer.roundedGradient(x, y, w, h, h / 2f, Theme.bgTop(), Theme.bgBottom());
        NVGRenderer.roundedOutline(x, y, w, h, h / 2f, Math.max(1f, S), Render2DUtil.withAlpha(0xFFFF3B55, 0.8f * pulse));
        NVGRenderer.textCentered(BOLD, fs, txt, x + w / 2f, y + h / 2f, 0xFFFFFFFF);
        NVGRenderer.alpha(1f);
    }
}