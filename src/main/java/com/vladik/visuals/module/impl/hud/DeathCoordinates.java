package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.module.setting.StringSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Locale;

public class DeathCoordinates extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    // Settings
    private final BooleanSetting enabled = add(new BooleanSetting("Enabled", true));
    private final ModeSetting position = add(new ModeSetting("Position", "Top Right",
            "Top Left", "Top Right", "Bottom Left", "Bottom Right", "Center"));
    private final NumberSetting offsetX = add(new NumberSetting("Offset X", 0, -1000, 1000, 1));
    private final NumberSetting offsetY = add(new NumberSetting("Offset Y", 0, -1000, 1000, 1));
    private final NumberSetting padding = add(new NumberSetting("Padding", 12, 4, 30, 1));
    private final NumberSetting cornerRadius = add(new NumberSetting("Corner Radius", 8, 0, 20, 1));
    private final ColorSetting bgColor = add(new ColorSetting("Background", 0xE01A1A1A));
    private final ColorSetting borderColor = add(new ColorSetting("Border", 0xFF4ADE80));
    private final ColorSetting textColor = add(new ColorSetting("Text", 0xFFFFFFFF));
    private final ColorSetting labelColor = add(new ColorSetting("Label Color", 0xFF4ADE80));
    private final BooleanSetting showDimension = add(new BooleanSetting("Show Dimension", true));
    private final BooleanSetting showWorldName = add(new BooleanSetting("Show World/Server", true));
    private final BooleanSetting showWhenEmpty = add(new BooleanSetting("Show When No Data", true));

    // Persistent data stored in StringSetting (survives restarts)
    private final StringSetting savedCoords = add(new StringSetting("Saved Coords", "", 500));
    private final StringSetting savedDimension = add(new StringSetting("Saved Dimension", "", 100));
    private final StringSetting savedWorldName = add(new StringSetting("Saved World", "", 200));

    // Animation
    private final AnimationUtil.Smooth anim = new AnimationUtil.Smooth(0f, 10f);

    // State
    private boolean wasDead = false;

    public DeathCoordinates() {
        super("Death Coordinates", "Показує координати останньої смерті. Зберігаються після перезаходу.", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    protected void onEnable() {
        anim.set(1f);
    }

    @Override
    protected void onDisable() {
        anim.set(0f);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;

        ClientPlayerEntity player = mc.player;
        boolean isDead = player.getHealth() <= 0f || mc.currentScreen instanceof DeathScreen;
        boolean justDied = isDead && !wasDead;

        if (justDied) {
            // Player just died - save coordinates
            saveDeathData();
        }

        wasDead = isDead;
    }

    private void saveDeathData() {
        if (mc.player == null || mc.world == null) return;

        BlockPos pos = mc.player.getBlockPos();
        RegistryKey<World> dimensionKey = mc.world.getRegistryKey();
        String dimensionName = formatDimensionName(dimensionKey);
        String worldName = getWorldName();

        // Save to StringSettings (these persist in config)
        savedCoords.setValue(String.format(Locale.ROOT, "%d %d %d", pos.getX(), pos.getY(), pos.getZ()));
        savedDimension.setValue(dimensionName);
        savedWorldName.setValue(worldName);
    }

    private String formatDimensionName(RegistryKey<World> dimensionKey) {
        Identifier id = dimensionKey.getValue();
        String namespace = id.getNamespace();
        String path = id.getPath();

        // Make it more readable
        if (namespace.equals("minecraft")) {
            return switch (path) {
                case "overworld" -> "Overworld";
                case "the_nether" -> "Nether";
                case "the_end" -> "End";
                default -> capitalize(path.replace("_", " "));
            };
        }
        return capitalize(path.replace("_", " "));
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        StringBuilder sb = new StringBuilder();
        boolean capitalizeNext = true;
        for (char c : s.toCharArray()) {
            if (c == ' ') {
                sb.append(' ');
                capitalizeNext = true;
            } else if (capitalizeNext) {
                sb.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private String getWorldName() {
        // Check if we're on a server (multiplayer)
        if (mc.isInSingleplayer()) {
            return "Singleplayer";
        }
        // For multiplayer, try to get server address
        try {
            var serverEntry = mc.getCurrentServerEntry();
            if (serverEntry != null && serverEntry.address != null && !serverEntry.address.isEmpty()) {
                return serverEntry.address;
            }
        } catch (Exception ignored) {
        }
        return "Multiplayer";
    }

    @Override
    public boolean usesNVG() {
        return true;
    }

    @Override
    public void onRenderNVG() {
        if (!enabled.isEnabled()) return;
        if (mc.player == null) return;

        float a = (float) (toggleAnimation.get() * anim.get());
        if (a < 0.01f) return;

        float S = NVGRenderer.scale();
        float fs = 13f * S;
        float pad = padding.getFloat() * S;
        float radius = cornerRadius.getFloat() * S;

        // Get saved data
        String coordsStr = savedCoords.getValue();
        String dimensionStr = savedDimension.getValue();
        String worldStr = savedWorldName.getValue();

        boolean hasData = coordsStr != null && !coordsStr.isEmpty();

        // If no data and not set to show when empty, don't render
        if (!hasData && !showWhenEmpty.isEnabled()) return;

        String xStr, yStr, zStr;
        String coordsDisplay;
        String dimDisplay;
        String worldDisplay;

        if (hasData) {
            // Parse coordinates
            String[] parts = coordsStr.split(" ");
            if (parts.length >= 3) {
                xStr = parts[0];
                yStr = parts[1];
                zStr = parts[2];
            } else {
                xStr = yStr = zStr = "?";
            }
            coordsDisplay = String.format("XYZ: %s  %s  %s", xStr, yStr, zStr);
            dimDisplay = dimensionStr != null && !dimensionStr.isEmpty() ? "Dimension: " + dimensionStr : "";
            worldDisplay = worldStr != null && !worldStr.isEmpty() ? "Server: " + worldStr : "";
        } else {
            coordsDisplay = "XYZ: --  --  --";
            dimDisplay = "Dimension: --";
            worldDisplay = "Server: --";
        }

        // Calculate text widths
        float coordsW = NVGRenderer.textWidth(BOLD, fs, coordsDisplay);
        float dimW = NVGRenderer.textWidth(REG, fs, dimDisplay);
        float worldW = NVGRenderer.textWidth(REG, fs, worldDisplay);
        float maxTextW = Math.max(coordsW, Math.max(dimW, worldW));

        int lines = 1;
        if (showDimension.isEnabled()) lines++;
        if (showWorldName.isEnabled()) lines++;

        float lineH = 20f * S;
        float w = pad * 2 + maxTextW + 24f * S; // extra space for icon
        float h = pad * 2 + lines * lineH;

        // Position based on setting
        int sw = NVGRenderer.screenW();
        int sh = NVGRenderer.screenH();
        float offX = offsetX.getFloat() * S;
        float offY = offsetY.getFloat() * S;

        float x, y;
        switch (position.getValue()) {
            case "Top Left" -> {
                x = pad + offX + hudOffX;
                y = pad + offY + hudOffY;
            }
            case "Top Right" -> {
                x = sw - w - pad + offX + hudOffX;
                y = pad + offY + hudOffY;
            }
            case "Bottom Left" -> {
                x = pad + offX + hudOffX;
                y = sh - h - pad + offY + hudOffY;
            }
            case "Bottom Right" -> {
                x = sw - w - pad + offX + hudOffX;
                y = sh - h - pad + offY + hudOffY;
            }
            case "Center" -> {
                x = (sw - w) / 2f + offX + hudOffX;
                y = (sh - h) / 2f + offY + hudOffY;
            }
            default -> {
                x = sw - w - pad + offX + hudOffX;
                y = pad + offY + hudOffY;
            }
        }

        setBounds((int) x, (int) y, (int) w, (int) h);

        NVGRenderer.alpha(a);

        // Background
        NVGRenderer.panel(x, y, w, h, radius, S);

        // Border
        int borderCol = borderColor.getValue() | 0xFF000000;
        NVGRenderer.roundedOutline(x, y, w, h, radius, Math.max(1f, S), borderCol);

        // Icon/indicator
        float iconSize = 16f * S;
        float iconX = x + pad;
        float iconY = y + h / 2f;
        int accentCol = hasData ? borderCol : Theme.TEXT_DIM;

        NVGRenderer.roundedRect(iconX, iconY - iconSize / 2f, iconSize, iconSize, radius * 0.5f, Render2DUtil.withAlpha(accentCol, hasData ? 0.2f : 0.1f));
        NVGRenderer.roundedOutline(iconX, iconY - iconSize / 2f, iconSize, iconSize, radius * 0.5f, Math.max(1f, S), accentCol);
        NVGRenderer.textCentered(BOLD, 12f * S, hasData ? "†" : "?", iconX + iconSize / 2f, iconY, accentCol);

        // Text
        float textX = iconX + iconSize + 8f * S;
        float textY = y + pad;
        int labelCol = labelColor.getValue() | 0xFF000000;
        int txtCol = textColor.getValue() | 0xFF000000;
        int dimCol = hasData ? Theme.TEXT_MID : Theme.TEXT_DIM;

        // Coordinates line
        NVGRenderer.text(BOLD, fs, "Death:", textX, textY + lineH / 2f, labelCol);
        NVGRenderer.text(REG, fs, coordsDisplay, textX + NVGRenderer.textWidth(BOLD, fs, "Death: ") + 4f * S, textY + lineH / 2f, txtCol);
        textY += lineH;

        // Dimension line
        if (showDimension.isEnabled()) {
            NVGRenderer.text(REG, fs, "Dimension:", textX, textY + lineH / 2f, labelCol);
            NVGRenderer.text(REG, fs, hasData ? dimensionStr : "--", textX + NVGRenderer.textWidth(REG, fs, "Dimension: ") + 4f * S, textY + lineH / 2f, dimCol);
            textY += lineH;
        }

        // World/Server line
        if (showWorldName.isEnabled()) {
            NVGRenderer.text(REG, fs, "Server:", textX, textY + lineH / 2f, labelCol);
            NVGRenderer.text(REG, fs, hasData ? worldStr : "--", textX + NVGRenderer.textWidth(REG, fs, "Server: ") + 4f * S, textY + lineH / 2f, dimCol);
        }

        NVGRenderer.alpha(1f);
    }

    /** Call this to manually clear the death coordinates (e.g., from a command) */
    public void clearDeathData() {
        savedCoords.setValue("");
        savedDimension.setValue("");
        savedWorldName.setValue("");
    }

    public boolean hasDeathData() {
        return savedCoords.getValue() != null && !savedCoords.getValue().isEmpty();
    }
}