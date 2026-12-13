package com.vladik.visuals.module.impl.misc;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.Theme;

public class InterfaceModule extends Module {
    private static final String PACK_ID = "vladikvisuals:purple";

    private final ModeSetting style = add(new ModeSetting("Style", "Glass",
            "Glass",
            "Purple",
            "Peppa Pink 🐷",
            "Smeshariki Blue 🔵",
            "SpongeBob Yellow 🍍",
            "Mario Red 🍄",
            "Sonic Blue 🦔",
            "Pikachu Yellow ⚡",
            "Stitch Blue 👽",
            "Kirby Pink 🎈",
            "Minecraft Green 🟢"
    ));
    private final NumberSetting opacity = add(new NumberSetting("Opacity", 0.55, 0.2, 1.0, 0.05));
    private final BooleanSetting vanillaUi = add(new BooleanSetting("Minecraft UI", true));

    private Boolean lastPurple;
    private boolean warned;

    public InterfaceModule() {
        super("Interface", "Стиль інтерфейсу: теми з персонажами 🎨", Category.MISC);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        Theme.style = switch (style.getValue()) {
            case "Glass" -> Theme.Style.GLASS;
            case "Purple" -> Theme.Style.PURPLE;
            case "Peppa Pink 🐷" -> Theme.Style.PEPPA_PINK;
            case "Smeshariki Blue 🔵" -> Theme.Style.SMESHARIKI_BLUE;
            case "SpongeBob Yellow 🍍" -> Theme.Style.SPONGEBOB_YELLOW;
            case "Mario Red 🍄" -> Theme.Style.MARIO_RED;
            case "Sonic Blue 🦔" -> Theme.Style.SONIC_BLUE;
            case "Pikachu Yellow ⚡" -> Theme.Style.PIKACHU_YELLOW;
            case "Stitch Blue 👽" -> Theme.Style.STITCH_BLUE;
            case "Kirby Pink 🎈" -> Theme.Style.KIRBY_PINK;
            case "Minecraft Green 🟢" -> Theme.Style.MINECRAFT_GREEN;
            default -> Theme.Style.GLASS;
        };
        Theme.opacity = opacity.getFloat();
        applyPack();
    }

    /** Вмикає/вимикає фіолетовий пак для кнопок та інвентаря Minecraft. */
    private void applyPack() {
        if (mc.getOverlay() != null) return; // ресурси ще вантажаться
        boolean purple = vanillaUi.isEnabled() && style.is("Purple");
        if (lastPurple != null && lastPurple == purple) return;
        lastPurple = purple;

        var manager = mc.getResourcePackManager();
        if (!manager.getIds().contains(PACK_ID)) {
            if (!warned) {
                warned = true;
                VladikVisuals.LOGGER.warn("[UI] Пак {} не знайдено. Доступні: {}", PACK_ID, manager.getIds());
            }
            return;
        }
        boolean changed = purple ? manager.enable(PACK_ID) : manager.disable(PACK_ID);
        if (changed) mc.options.refreshResourcePacks(manager);
    }
}