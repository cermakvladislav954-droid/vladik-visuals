package com.vladik.visuals.module.impl.player;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;

public class Trails extends Module {
    private static final class Pt {
        final double x, y, z;
        final long t;
        Pt(double x, double y, double z, long t) { this.x = x; this.y = y; this.z = z; this.t = t; }
    }

    private final NumberSetting length = add(new NumberSetting("Length (s)", 1.4, 0.4, 3.5, 0.1));
    private final NumberSetting width = add(new NumberSetting("Width", 6.0, 2.0, 16.0, 0.5));
    private final BooleanSetting thirdOnly = add(new BooleanSetting("Third person only", false));
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));

    private final ArrayDeque<Pt> pts = new ArrayDeque<>();
    private final float[] a = new float[3], b = new float[3];

    public Trails() {
        super("Trails", "Світний шлейф за гравцем", Category.PLAYER);
        setEnabled(true);
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null || !Projector.update()) return;
        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();
        long now = System.currentTimeMillis();
        float lifeMs = length.getFloat() * 1000f;

        Vec3d pos = mc.player.getLerpedPos(Projector.partial());
        Pt last = pts.peekLast();
        if (last == null || sq(last.x - pos.x, last.y - (pos.y + 0.1), last.z - pos.z) > 0.0064) {
            pts.addLast(new Pt(pos.x, pos.y + 0.1, pos.z, now));
        }
        while (!pts.isEmpty() && now - pts.peekFirst().t > lifeMs) pts.pollFirst();

        if (thirdOnly.isEnabled() && mc.options.getPerspective().isFirstPerson()) return;
        if (pts.size() < 2) return;

        Pt[] arr = pts.toArray(new Pt[0]);
        int acc = accent.getValue() | 0xFF000000;
        float timeSec = now / 1000f;

        NVGRenderer.additive(true);
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < arr.length - 1; i++) {
                Pt p0 = arr[i], p1 = arr[i + 1];
                if (sq(p0.x - p1.x, p0.y - p1.y, p0.z - p1.z) > 9.0) continue; // телепорт: не з'єднуємо
                if (!Projector.project(p0.x, p0.y, p0.z, a) || !Projector.project(p1.x, p1.y, p1.z, b)) continue;

                float age = (now - p1.t) / lifeMs;
                float fade = (float) Math.pow(Math.max(0f, 1f - age), 1.4) * master;
                float w = width.getFloat() * S * (1f - 0.75f * age);
                float pw = pass == 0 ? w * 3.2f : pass == 1 ? w * 1.6f : w * 0.7f;
                float pa = pass == 0 ? 0.10f : pass == 1 ? 0.26f : 0.9f;
                float k = 0.5f + 0.5f * (float) Math.sin(i * 0.14 + timeSec * 2.0);
                int col = Render2DUtil.lerpColor(acc, Theme.accent2(), k);
                if (pass == 2) col = Render2DUtil.lerpColor(col, 0xFFFFFFFF, 0.4f);
                NVGRenderer.line(a[0], a[1], b[0], b[1], pw, Render2DUtil.withAlpha(col, pa * fade));
            }
        }
        NVGRenderer.additive(false);
    }

    private static double sq(double x, double y, double z) { return x * x + y * y + z * z; }
}