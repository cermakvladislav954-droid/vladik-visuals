package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.render.Draw3D;
import com.vladik.visuals.render.NVGRenderer;
import com.vladik.visuals.render.Projector;
import com.vladik.visuals.render.Render2DUtil;
import com.vladik.visuals.render.Theme;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatEventMarkers extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Pulse", "Pulse", "Beacon", "Ring", "Cross", "Sphere"));
    private final ModeSetting expireMode = add(new ModeSetting("Expire Mode", "Timed", "Timed", "Persistent", "Until Death"));
    private final NumberSetting size = add(new NumberSetting("Size", 1.5, 0.3, 5.0, 0.1));
    private final NumberSetting duration = add(new NumberSetting("Duration (s)", 300.0, 10.0, 1800.0, 10.0));
    private final NumberSetting maxMarkers = add(new NumberSetting("Max markers", 20, 1, 100, 1));
    private final NumberSetting clearKey = add(new NumberSetting("Clear Markers Key", 0, 0, 348, 1)); // 0 = none, uses GLFW key codes
    private final NumberSetting markPosKey = add(new NumberSetting("Mark Position Key", 0, 0, 348, 1)); // 0 = none, marks your current position
    private final BooleanSetting showTime = add(new BooleanSetting("Show time left", true));
    private final BooleanSetting showCoords = add(new BooleanSetting("Show coords", true));
    private final BooleanSetting showEventName = add(new BooleanSetting("Show event name", true));
    private final BooleanSetting sound = add(new BooleanSetting("Play sound", true));
    private final BooleanSetting debug = add(new BooleanSetting("Debug chat", false));
    private final BooleanSetting autoMarkPosition = add(new BooleanSetting("Auto-mark on keyword (no coords)", false)); // marks player pos if event keyword found but no coords
    private final ColorSetting accent = add(new ColorSetting("Accent", Theme.accent()));
    private final ColorSetting textColor = add(new ColorSetting("Text color", Theme.TEXT));

    // Patterns for detecting events in chat - more flexible for different servers
    private static final Pattern COORD_PATTERN = Pattern.compile("([-+]?\\d+)\\s*[~,]\\s*(\\d+)\\s*[~,]\\s*([-+]?\\d+)");
    private static final Pattern COORD_PATTERN_2 = Pattern.compile("[xyzXYZ]\\s*[:=]\\s*([-+]?\\d+).*?[xyzXYZ]\\s*[:=]\\s*(\\d+).*?[xyzXYZ]\\s*[:=]\\s*([-+]?\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern COORD_PATTERN_3 = Pattern.compile("\\(([-+]?\\d+),\\s*(\\d+),\\s*([-+]?\\d+)\\)");
    // Fantasyme style: "на 100 64 -200" or "координаты: 100 64 -200"
    private static final Pattern COORD_PATTERN_4 = Pattern.compile("(?:на|координаты|coords|pos|position|location)[^\\d]*([-+]?\\d+)\\s+(\\d+)\\s+([-+]?\\d+)", Pattern.CASE_INSENSITIVE);
    // "X: 100 Y: 64 Z: -200" with any separators
    private static final Pattern COORD_PATTERN_5 = Pattern.compile("[xX]\\s*[:=]\\s*([-+]?\\d+).*?[yY]\\s*[:=]\\s*(\\d+).*?[zZ]\\s*[:=]\\s*([-+]?\\d+)", Pattern.CASE_INSENSITIVE);
    // Fantasyme: "загадочный маяк на координатах 100 64 -200" or similar
    private static final Pattern COORD_PATTERN_7 = Pattern.compile("(?:майак|маяк|beacon|airdrop|эйрдроп|дроп|drop|сундук|chest|карта|map)[^\\d]*([-+]?\\d+)\\s+(\\d+)\\s+([-+]?\\d+)", Pattern.CASE_INSENSITIVE);
    // Just three numbers in a row (last resort)
    private static final Pattern COORD_PATTERN_6 = Pattern.compile("\\b(\\d{1,3})\\s+(\\d{1,3})\\s+(\\d{1,3})\\b");
    private static final Pattern TIME_PATTERN = Pattern.compile("(?:через|through|in|за)\\s+(\\d+)\\s*(?:сек|секунд|seconds?|s|m|мин|minutes?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern EVENT_KEYWORDS = Pattern.compile("(?:ивент|event|спавн|spawn|босс|boss|рейд|raid|появ|появился|появилась|appeared|спавнится|will spawn|фантом|phantom|метка|waypoint|маркер|marker|точка|point|координаты|coords|загадочн(?:ый|ого|ий|ие)\\s+маяк|mysterious\\s+beacon|эйрдроп|airdrop|дроп|drop|сундук|chest|карта|map|clue|подарок|gift|приз|prize|награда|reward|загадочный|mayak|маяк|air drop|airdrop|supply|supply drop|supplydrop|капсула|capsule)", Pattern.CASE_INSENSITIVE);

    private final List<EventMarker> markers = new ArrayList<>();
    private long lastChatTime = 0;
    private boolean listenersRegistered = false;

    public ChatEventMarkers() {
        super("ChatEventMarkers", "Маркеры на координатах из чата (ивенты, спавны)", Category.WORLD);
        setEnabled(true);
    }

    private void registerListeners() {
        if (listenersRegistered) return;
        ClientReceiveMessageEvents.GAME.register(this::onGameMessage);
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        listenersRegistered = true;
    }

    @Override
    protected void onEnable() {
        markers.clear();
        registerListeners();
    }

    @Override
    protected void onDisable() {
        markers.clear();
    }

    private void onGameMessage(Text message, boolean overlay) {
        if (!isEnabled()) return;
        onChatMessage(message);
    }

    private boolean wasDead = false;
    private boolean clearKeyPressed = false;
    private boolean markPosKeyPressed = false;

    private void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        // Handle clear key
        int clearKeyCode = clearKey.getInt();
        if (clearKeyCode != 0) {
            long window = client.getWindow().getHandle();
            boolean pressed = GLFW.glfwGetKey(window, clearKeyCode) == GLFW.GLFW_PRESS;
            if (pressed && !clearKeyPressed) {
                markers.clear();
                if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] Markers cleared manually");
            }
            clearKeyPressed = pressed;
        }

        // Handle mark position key (manual marker at player position)
        int markPosKeyCode = markPosKey.getInt();
        if (markPosKeyCode != 0) {
            long window = client.getWindow().getHandle();
            boolean pressed = GLFW.glfwGetKey(window, markPosKeyCode) == GLFW.GLFW_PRESS;
            if (pressed && !markPosKeyPressed) {
                int x = (int) Math.round(client.player.getX());
                int y = (int) Math.round(client.player.getY());
                int z = (int) Math.round(client.player.getZ());
                addMarker(x, y, z, 300, "Manual", "Manual marker at player position");
                if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] Manual marker at {} {} {}", x, y, z);
            }
            markPosKeyPressed = pressed;
        }

        // Handle "Until Death" expire mode - clear markers on death
        boolean isDead = client.player.isDead();
        if (expireMode.is("Until Death") && isDead && !wasDead) {
            markers.clear();
        }
        wasDead = isDead;

        // Clean up expired markers (skip if Persistent or Until Death)
        if (!expireMode.is("Persistent") && !expireMode.is("Until Death")) {
            long now = System.currentTimeMillis();
            markers.removeIf(m -> now - m.created > m.durationMs);
        }

        // Limit max markers
        while (markers.size() > maxMarkers.getValue()) {
            markers.remove(0);
        }
    }

    /**
     * Call this when a chat message is received to detect events
     */
    public void onChatMessage(Text message) {
        if (!isEnabled()) return;

        String text = message.getString();
        lastChatTime = System.currentTimeMillis();

        // Debug: log all chat messages when debug is enabled
        if (debug.isEnabled()) {
            VladikVisuals.LOGGER.info("[ChatEventMarkers] Chat: {}", text);
        }

        // Check if message contains event keywords
        if (!EVENT_KEYWORDS.matcher(text).find()) {
            if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] No event keywords found");
            return;
        }

        // Try multiple coordinate patterns
        Matcher coordMatcher = COORD_PATTERN.matcher(text);
        int x = 0, y = 0, z = 0;
        boolean found = false;
        String matchedCoords = "";

        if (coordMatcher.find()) {
            found = true;
            matchedCoords = coordMatcher.group(0);
        } else {
            coordMatcher = COORD_PATTERN_2.matcher(text);
            if (coordMatcher.find()) {
                found = true;
                matchedCoords = coordMatcher.group(0);
            } else {
                coordMatcher = COORD_PATTERN_3.matcher(text);
                if (coordMatcher.find()) {
                    found = true;
                    matchedCoords = coordMatcher.group(0);
                } else {
                    coordMatcher = COORD_PATTERN_4.matcher(text);
                    if (coordMatcher.find()) {
                        found = true;
                        matchedCoords = coordMatcher.group(0);
                    } else {
                        coordMatcher = COORD_PATTERN_5.matcher(text);
                        if (coordMatcher.find()) {
                            found = true;
                            matchedCoords = coordMatcher.group(0);
                        } else {
                            coordMatcher = COORD_PATTERN_7.matcher(text);
                            if (coordMatcher.find()) {
                                found = true;
                                matchedCoords = coordMatcher.group(0);
                            } else {
                                coordMatcher = COORD_PATTERN_6.matcher(text);
                                if (coordMatcher.find()) {
                                    // Only use pattern 6 if we have event keywords nearby
                                    // Check if there are event words within 30 chars of the match
                                    int matchStart = coordMatcher.start();
                                    int checkStart = Math.max(0, matchStart - 30);
                                    int checkEnd = Math.min(text.length(), matchStart + 30);
                                    String context = text.substring(checkStart, checkEnd);
                                    if (EVENT_KEYWORDS.matcher(context).find()) {
                                        found = true;
                                        matchedCoords = coordMatcher.group(0);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!found) {
            if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] Event keywords found but no coordinates detected");
            // Auto-mark at player position if enabled
            if (autoMarkPosition.isEnabled() && mc.player != null) {
                int px = (int) Math.round(mc.player.getX());
                int py = (int) Math.round(mc.player.getY());
                int pz = (int) Math.round(mc.player.getZ());
                addMarker(px, py, pz, 300, "Event", text);
                if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] Auto-marked at player position {} {} {}", px, py, pz);
            }
            return;
        }

        try {
            x = Integer.parseInt(coordMatcher.group(1));
            y = Integer.parseInt(coordMatcher.group(2));
            z = Integer.parseInt(coordMatcher.group(3));

            // Validate coordinates are reasonable for Minecraft
            if (x < -30000000 || x > 30000000 || y < -64 || y > 320 || z < -30000000 || z > 30000000) {
                if (debug.isEnabled()) VladikVisuals.LOGGER.info("[ChatEventMarkers] Coordinates out of range: {} {} {}", x, y, z);
                return;
            }

            // Try to extract time
            int timeSeconds = 30; // default
            Matcher timeMatcher = TIME_PATTERN.matcher(text);
            if (timeMatcher.find()) {
                String timeStr = timeMatcher.group(1);
                String timeUnit = timeMatcher.group(0).toLowerCase();
                int value = Integer.parseInt(timeStr);
                if (timeUnit.contains("м") || timeUnit.contains("min")) {
                    value *= 60;
                }
                timeSeconds = value;
            }

            // Extract event name (words before coordinates)
            String eventName = "Event";
            int coordIndex = text.indexOf(matchedCoords);
            if (coordIndex > 10) {
                String beforeCoords = text.substring(0, coordIndex).trim();
                String[] words = beforeCoords.split("\\s+");
                if (words.length > 0) {
                    // Get last meaningful word
                    for (int i = words.length - 1; i >= 0; i--) {
                        String w = words[i].replaceAll("[^а-яА-Яa-zA-Z0-9]", "");
                        if (w.length() > 1) {
                            eventName = w;
                            break;
                        }
                    }
                }
            }

            if (debug.isEnabled()) {
                VladikVisuals.LOGGER.info("[ChatEventMarkers] Marker added: {} at {} ~ {} ~ {} ({}s)", eventName, x, y, z, timeSeconds);
            }

            addMarker(x, y, z, timeSeconds, eventName, text);

        } catch (NumberFormatException e) {
            if (debug.isEnabled()) VladikVisuals.LOGGER.warn("[ChatEventMarkers] Failed to parse coordinates", e);
        }
    }

    private void addMarker(int x, int y, int z, int timeSeconds, String eventName, String fullText) {
        long durationMs;
        if (expireMode.is("Persistent")) {
            durationMs = Long.MAX_VALUE; // Never expires automatically
        } else if (expireMode.is("Until Death")) {
            durationMs = Long.MAX_VALUE; // Will be cleared on death
        } else {
            durationMs = (long) (timeSeconds * 1000);
            // Cap at configured max duration
            long maxMs = (long) (duration.getValue() * 1000);
            if (durationMs > maxMs) durationMs = maxMs;
        }

        EventMarker marker = new EventMarker(x, y, z, durationMs, eventName, fullText);
        markers.add(marker);

        if (sound.isEnabled()) {
            mc.player.playSound(net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.5f, 1.2f);
        }
    }

    @Override
    public boolean usesNVG() { return true; }

    @Override
    public void onRenderNVG() {
        if (mc.player == null || mc.world == null || markers.isEmpty()) return;
        if (!Projector.update()) return;

        float master = (float) toggleAnimation.get();
        float S = NVGRenderer.scale();

        for (EventMarker marker : markers) {
            long elapsed = System.currentTimeMillis() - marker.created;
            if (elapsed > marker.durationMs) continue;

            float progress = elapsed / (float) marker.durationMs;
            float life = 1f - progress;
            float v = life * master;
            if (v < 0.01f) continue;

            Vec3d pos = new Vec3d(marker.x, marker.y, marker.z);
            float[] screen = new float[3];
            if (!Projector.project(pos.x, pos.y, pos.z, screen)) continue;

            float sx = screen[0], sy = screen[1], scale = screen[2];
            int baseColor = accent.getValue() | 0xFF000000;
            int txtColor = textColor.getValue() | 0xFF000000;

            // Pulsing effect
            float pulse = (float) (Math.sin(System.currentTimeMillis() * 0.006) * 0.15 + 1f);
            float sz = size.getFloat() * pulse * (0.5f + life * 0.5f);

            NVGRenderer.additive(true);
            renderMarker(sx, sy, sz * scale, baseColor, v, S);
            NVGRenderer.additive(false);

            // Render text info
            float ty = sy - sz * scale * 1.5f - 12f * S;
            if (showEventName.isEnabled()) {
                NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, 14f * S, marker.eventName, sx, ty, Render2DUtil.withAlpha(txtColor, v));
                ty -= 18f * S;
            }
            if (showCoords.isEnabled()) {
                String coords = String.format("%d ~ %d ~ %d", marker.x, marker.y, marker.z);
                NVGRenderer.textCentered(NVGRenderer.FONT_REGULAR, 12f * S, coords, sx, ty, Render2DUtil.withAlpha(Theme.TEXT_MID, v));
                ty -= 16f * S;
            }
            if (showTime.isEnabled() && !expireMode.is("Persistent") && !expireMode.is("Until Death")) {
                int remaining = (int) Math.ceil((marker.durationMs - elapsed) / 1000f);
                NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, 13f * S, remaining + "s", sx, ty, Render2DUtil.withAlpha(0xFFFFD700, v));
            } else if (showTime.isEnabled() && expireMode.is("Persistent")) {
                NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, 13f * S, "∞", sx, ty, Render2DUtil.withAlpha(0xFFFFD700, v));
            } else if (showTime.isEnabled() && expireMode.is("Until Death")) {
                NVGRenderer.textCentered(NVGRenderer.FONT_BOLD, 13f * S, "☠", sx, ty, Render2DUtil.withAlpha(0xFFFFD700, v));
            }
        }
    }

    private void renderMarker(float cx, float cy, float radius, int color, float alpha, float S) {
        switch (mode.getValue()) {
            case "Pulse" -> renderPulse(cx, cy, radius, color, alpha, S);
            case "Beacon" -> renderBeacon(cx, cy, radius, color, alpha, S);
            case "Ring" -> renderRing(cx, cy, radius, color, alpha, S);
            case "Cross" -> renderCross(cx, cy, radius, color, alpha, S);
            case "Sphere" -> renderSphere(cx, cy, radius, color, alpha, S);
        }
    }

    private void renderPulse(float cx, float cy, float radius, int color, float alpha, float S) {
        float time = System.currentTimeMillis() * 0.003f;
        for (int i = 0; i < 3; i++) {
            float p = (time + i * 2.094f) % (float) (Math.PI * 2);
            float r = radius * (0.5f + 0.5f * (float) Math.sin(p));
            float a = alpha * (1f - p / (float) (Math.PI * 2)) * 0.6f;
            NVGRenderer.circle(cx, cy, r, Render2DUtil.withAlpha(color, a));
            NVGRenderer.radialGlow(cx, cy, r * 2f, Render2DUtil.withAlpha(color, a * 0.4f));
        }
        NVGRenderer.circle(cx, cy, radius * 0.3f, Render2DUtil.withAlpha(0xFFFFFFFF, alpha));
    }

    private void renderBeacon(float cx, float cy, float radius, int color, float alpha, float S) {
        float time = System.currentTimeMillis() * 0.002f;
        // Vertical beam
        float beamH = radius * 8f;
        NVGRenderer.pathBegin();
        NVGRenderer.pathMove(cx - radius * 0.3f, cy);
        NVGRenderer.pathLine(cx - radius * 0.3f, cy - beamH);
        NVGRenderer.pathLine(cx + radius * 0.3f, cy - beamH);
        NVGRenderer.pathLine(cx + radius * 0.3f, cy);
        NVGRenderer.pathClose();
        NVGRenderer.pathFill(Render2DUtil.withAlpha(color, alpha * 0.15f));

        // Rotating rings
        for (int i = 0; i < 4; i++) {
            float ang = time + i * 1.57f;
            float r = radius * (0.6f + 0.4f * (float) Math.sin(time * 1.5f + i));
            NVGRenderer.pathBegin();
            NVGRenderer.pathMove(cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r * 0.3f);
            for (int j = 1; j <= 8; j++) {
                float a = ang + j * 0.785f;
                NVGRenderer.pathLine(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r * 0.3f);
            }
            NVGRenderer.pathClose();
            NVGRenderer.pathFill(Render2DUtil.withAlpha(color, alpha * 0.3f * (1f - i * 0.2f)));
        }

        // Center glow
        NVGRenderer.radialGlow(cx, cy, radius * 1.5f, Render2DUtil.withAlpha(color, alpha * 0.5f));
        NVGRenderer.circle(cx, cy, radius * 0.4f, Render2DUtil.withAlpha(0xFFFFFFFF, alpha));
    }

    private void renderRing(float cx, float cy, float radius, int color, float alpha, float S) {
        float time = System.currentTimeMillis() * 0.0015f;
        for (int layer = 0; layer < 3; layer++) {
            float r = radius * (1f + layer * 0.4f) * (0.9f + 0.1f * (float) Math.sin(time + layer));
            float w = Math.max(1.5f, 2.5f * S * (1f - layer * 0.2f));
            float a = alpha * (1f - layer * 0.25f);
            Draw3D.glowLine(cx - r, cy, cx + r, cy, w, color, a);
            Draw3D.glowLine(cx, cy - r, cx, cy + r, w, color, a);

            // Rotating segments
            for (int i = 0; i < 8; i++) {
                float ang = time * (1f + layer * 0.3f) + i * 0.785f;
                float x1 = cx + (float) Math.cos(ang) * r * 0.7f;
                float y1 = cy + (float) Math.sin(ang) * r * 0.7f;
                float x2 = cx + (float) Math.cos(ang) * r;
                float y2 = cy + (float) Math.sin(ang) * r;
                NVGRenderer.line(x1, y1, x2, y2, w * 0.6f, Render2DUtil.withAlpha(color, a * 0.7f));
            }
        }
        NVGRenderer.circle(cx, cy, radius * 0.35f, Render2DUtil.withAlpha(0xFFFFFFFF, alpha));
    }

    private void renderCross(float cx, float cy, float radius, int color, float alpha, float S) {
        float time = System.currentTimeMillis() * 0.001f;
        float len = radius * 1.8f;
        float w = Math.max(2f, 3f * S);

        // Rotating cross
        for (int pass = 0; pass < 2; pass++) {
            float ang = time + pass * 0.785f;
            float c = (float) Math.cos(ang);
            float s = (float) Math.sin(ang);
            Draw3D.glowLine(cx - c * len, cy - s * len, cx + c * len, cy + s * len, w, color, alpha);
        }

        // Corner brackets
        float b = radius * 0.6f;
        float bw = Math.max(2f, 3.5f * S);
        for (int i = 0; i < 4; i++) {
            float dx = (i & 1) == 0 ? -1 : 1;
            float dy = (i & 2) == 0 ? -1 : 1;
            float x = cx + dx * b, y = cy + dy * b;
            NVGRenderer.line(x, y - b * 0.5f, x, y + b * 0.5f, bw, Render2DUtil.withAlpha(color, alpha));
            NVGRenderer.line(x - b * 0.5f, y, x + b * 0.5f, y, bw, Render2DUtil.withAlpha(color, alpha));
        }

        NVGRenderer.circle(cx, cy, radius * 0.25f, Render2DUtil.withAlpha(0xFFFFFFFF, alpha));
    }

    private void renderSphere(float cx, float cy, float radius, int color, float alpha, float S) {
        float time = System.currentTimeMillis() * 0.0008f;

        // Multiple concentric circles with varying alpha (sphere illusion)
        for (int i = 0; i < 12; i++) {
            float f = i / 11f;
            float r = radius * (0.3f + 0.7f * f);
            float a = alpha * (1f - f * 0.7f) * (0.7f + 0.3f * (float) Math.sin(time + f * 3f));
            int c = Render2DUtil.lerpColor(color, 0xFFFFFFFF, f * 0.3f);
            NVGRenderer.circle(cx, cy, r, Render2DUtil.withAlpha(c, a));
        }

        // Rotating meridians
        for (int m = 0; m < 3; m++) {
            float ang = time * 0.5f + m * 1.047f;
            float c = (float) Math.cos(ang);
            float s = (float) Math.sin(ang);
            NVGRenderer.pathBegin();
            for (int i = 0; i <= 20; i++) {
                float f = i / 20f * (float) Math.PI;
                float x = cx + c * radius * (float) Math.sin(f);
                float y = cy + s * radius * (float) Math.sin(f) * 0.4f - radius * (float) Math.cos(f) * 0.4f;
                if (i == 0) NVGRenderer.pathMove(x, y);
                else NVGRenderer.pathLine(x, y);
            }
            NVGRenderer.pathStroke(Math.max(1f, 2f * S), Render2DUtil.withAlpha(color, alpha * 0.4f));
        }

        // Highlight
        NVGRenderer.circle(cx - radius * 0.2f, cy - radius * 0.2f, radius * 0.25f, Render2DUtil.withAlpha(0xFFFFFFFF, alpha * 0.6f));
    }

    private static class EventMarker {
        final int x, y, z;
        final long durationMs;
        final long created;
        final String eventName;
        final String fullText;

        EventMarker(int x, int y, int z, long durationMs, String eventName, String fullText) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.durationMs = durationMs;
            this.created = System.currentTimeMillis();
            this.eventName = eventName;
            this.fullText = fullText;
        }
    }
}