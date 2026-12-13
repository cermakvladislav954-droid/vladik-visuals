package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Theme;

import java.util.ArrayList;
import java.util.List;

public class InfoHud extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;
    private static final String[] DIRS = {"South", "West", "North", "East"};

    private final BooleanSetting coords = add(new BooleanSetting("Coordinates", true));
    private final BooleanSetting speed = add(new BooleanSetting("Speed", true));
    private final BooleanSetting facing = add(new BooleanSetting("Facing", true));

    private final AnimationUtil.Smooth bps = new AnimationUtil.Smooth(0f, 8f);
    private double lastX, lastZ;
    private float rawBps;

    public InfoHud() {
        super("InfoHUD", "Координати, швидкість і напрямок", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
        rawBps = (float) Math.sqrt(dx * dx + dz * dz) * 20f;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null) return;
        float a = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        float fs = 14f * S, rowH = 26f * S;

        List<String[]> rows = new ArrayList<>();
        if (coords.isEnabled()) {
            rows.add(new String[]{"XYZ", Math.round(mc.player.getX()) + "  " + Math.round(mc.player.getY())
                    + "  " + Math.round(mc.player.getZ())});
        }
        if (speed.isEnabled()) {
            rows.add(new String[]{"Speed", String.format("%.1f b/s", bps.update(rawBps))});
        }
        if (facing.isEnabled()) {
            float yaw = ((mc.player.getYaw() % 360f) + 360f) % 360f;
            rows.add(new String[]{"Facing", DIRS[((int) ((yaw + 45f) / 90f)) & 3] + "  " + Math.round(yaw) + "°"});
        }
        if (rows.isEmpty()) return;

        float labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, NVGRenderer.textWidth(REG, fs, r[0]));
            valueW = Math.max(valueW, NVGRenderer.textWidth(BOLD, fs, r[1]));
        }
        float pad = 16f * S;
        float w = pad * 2 + labelW + 22f * S + valueW;
        float h = rows.size() * rowH + 16f * S;

        float x = 24f * S + hudOffX;
        float baseY = 24f * S + hudOffY;
        setBounds((int) x, (int) baseY, (int) w, (int) h);
        float y = baseY + (1f - a) * 10f * S;

        NVGRenderer.alpha(a);
        NVGRenderer.panel(x, y, w, h, 14f * S, S);
        for (int i = 0; i < rows.size(); i++) {
            float cy = y + 8f * S + i * rowH + rowH / 2f;
            NVGRenderer.text(REG, fs, rows.get(i)[0], x + pad, cy, Theme.TEXT_DIM);
            NVGRenderer.textRight(BOLD, fs, rows.get(i)[1], x + w - pad, cy, Theme.TEXT);
        }
        NVGRenderer.alpha(1f);
    }
}