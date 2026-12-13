package com.vladik.visuals.notification;

import com.vladik.visuals.anim.Animation;
import com.vladik.visuals.anim.Easing;
import com.vladik.visuals.module.Module;

import java.util.ArrayList;
import java.util.List;

public final class NotificationManager {
    private NotificationManager() {}

    public enum Type { ENABLED, DISABLED, INFO }

    public static final class Notification {
        public final String title;
        public String text;
        public Type type;
        public long created = System.currentTimeMillis();
        public final long duration;
        public final Animation anim = new Animation(Easing.EASE_OUT_CUBIC, 320);
        public boolean closing;

        Notification(String title, String text, Type type, long duration) {
            this.title = title;
            this.text = text;
            this.type = type;
            this.duration = duration;
        }
    }

    private static final int MAX = 4;
    private static final List<Notification> LIST = new ArrayList<>();

    public static boolean active;
    public static long durationMs = 2500;

    public static void push(String title, String text, Type type) {
        if (!active) return;

        // та сама картка вже є: оновлюємо її, а не створюємо нову
        for (Notification n : LIST) {
            if (!n.closing && n.title.equals(title)) {
                n.text = text;
                n.type = type;
                n.created = System.currentTimeMillis();
                return;
            }
        }

        Notification n = new Notification(title, text, type, durationMs);
        n.anim.run(1.0);
        LIST.add(n);
        while (LIST.size() > MAX) LIST.remove(0);
    }

    public static void moduleToggled(Module module, boolean enabled) {
        push(module.getName(), enabled ? "Enabled" : "Disabled",
                enabled ? Type.ENABLED : Type.DISABLED);
    }

    public static List<Notification> getAll() {
        return LIST;
    }

    public static void update() {
        long now = System.currentTimeMillis();
        for (Notification n : LIST) {
            if (!n.closing && now - n.created > n.duration) {
                n.closing = true;
                n.anim.run(0.0);
            }
        }
        LIST.removeIf(n -> n.closing && n.anim.isDone());
    }
}