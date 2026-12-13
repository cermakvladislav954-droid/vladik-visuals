package com.vladik.visuals.module.impl.hud;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.notification.NotificationManager;
import com.vladik.visuals.notification.NotificationManager.Notification;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;

import java.util.List;

public class NotificationsModule extends Module {
    private static final int REG = NVGRenderer.FONT_REGULAR;
    private static final int BOLD = NVGRenderer.FONT_BOLD;

    private final NumberSetting duration = add(new NumberSetting("Duration (s)", 2.5, 1, 6, 0.5));

    public NotificationsModule() {
        super("Notifications", "Спливаючі сповіщення про дії модулів", Category.HUD);
        setDraggable(true);
        setEnabled(true);
    }

    @Override
    protected void onEnable() {
        NotificationManager.active = true;
        NotificationManager.durationMs = (long) (duration.getValue() * 1000);
    }

    @Override
    protected void onDisable() {
        NotificationManager.active = false;
    }

    @Override
    public void onTick() {
        NotificationManager.durationMs = (long) (duration.getValue() * 1000);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        NotificationManager.update();
        float master = (float) toggleAnimation.get();
        List<Notification> list = NotificationManager.getAll();

        float S = NVGRenderer.scale();
        int sw = NVGRenderer.screenW(), sh = NVGRenderer.screenH();
        float baseBottom = sh - 24f * S + hudOffY;

        if (list.isEmpty()) {
            setBounds((int) (sw - 24f * S - 280f * S + hudOffX), (int) (baseBottom - 58f * S),
                    (int) (280f * S), (int) (58f * S));
            return;
        }

        float tfs = 16f * S, sfs = 14f * S;
        float y = baseBottom;
        float maxW = 0f;

        for (int i = list.size() - 1; i >= 0; i--) {
            Notification n = list.get(i);
            float own = (float) n.anim.get();
            float an = own * master;

            float tw = Math.max(NVGRenderer.textWidth(BOLD, tfs, n.title), NVGRenderer.textWidth(REG, sfs, n.text));
            float w = tw + 88f * S, h = 58f * S;
            maxW = Math.max(maxW, w);
            float baseX = sw - 24f * S - w + hudOffX;
            float x = baseX + (1f - an) * (w + 30f * S);
            float yy = y - h;

            int tint = switch (n.type) {
                case ENABLED -> 0xFF4ADE80;
                case DISABLED -> 0xFFF87171;
                case INFO -> Theme.accent();
            };
            String glyph = switch (n.type) {
                case ENABLED -> "+";
                case DISABLED -> "-";
                case INFO -> "i";
            };

            NVGRenderer.alpha(an);
            NVGRenderer.glow(x, yy, w, h, 14f * S, 16f * S, Render2DUtil.withAlpha(tint, 0.22f));
            NVGRenderer.panel(x, yy, w, h, 14f * S, S);

            float is = 34f * S;
            NVGRenderer.roundedRect(x + 14f * S, yy + (h - is) / 2f, is, is, 10f * S, Render2DUtil.withAlpha(tint, 0.22f));
            NVGRenderer.textCentered(BOLD, 20f * S, glyph, x + 14f * S + is / 2f, yy + h / 2f, tint);

            NVGRenderer.text(BOLD, tfs, n.title, x + 60f * S, yy + h / 2f - 9f * S, Theme.TEXT);
            NVGRenderer.text(REG, sfs, n.text, x + 60f * S, yy + h / 2f + 10f * S, Theme.TEXT_MID);

            float left = n.closing ? 0f : 1f - (System.currentTimeMillis() - n.created) / (float) n.duration;
            float bw = (w - 28f * S) * Math.max(0f, Math.min(1f, left));
            if (bw > 3f * S) {
                NVGRenderer.roundedRect(x + 14f * S, yy + h - 8f * S, bw, 3f * S, 1.5f * S,
                        Render2DUtil.withAlpha(tint, 0.85f));
            }

            y -= (h + 10f * S) * own;
        }
        NVGRenderer.alpha(1f);

        float top = y + 10f * S;
        setBounds((int) (sw - 24f * S - maxW + hudOffX), (int) top, (int) maxW,
                (int) Math.max(58f * S, baseBottom - top));
    }
}