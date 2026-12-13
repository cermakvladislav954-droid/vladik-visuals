package com.vladik.visuals.anim;

/** Згладжування на основі часу кадру (deltaTime). Не залежить від FPS. */
public final class AnimationUtil {
    private static long lastNanos = System.nanoTime();
    private static float deltaSeconds = 1f / 60f;

    private AnimationUtil() {}

    /** Викликається один раз на кадр (з ModuleManager). */
    public static void tick() {
        long now = System.nanoTime();
        float d = (now - lastNanos) / 1_000_000_000f;
        lastNanos = now;
        deltaSeconds = Math.max(0.0005f, Math.min(0.1f, d));
    }

    public static float dt() { return deltaSeconds; }

    public static float clamp01(float t) { return Math.max(0f, Math.min(1f, t)); }

    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    public static float easeOutCubic(float t) {
        float u = 1f - clamp01(t);
        return 1f - u * u * u;
    }

    public static float easeInOutCubic(float t) {
        t = clamp01(t);
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    /**
     * Експоненційне наближення до цілі. speed ~ 6 (повільно) .. 20 (швидко).
     * Результат однаковий і на 60, і на 240 FPS.
     */
    public static float approach(float current, float target, float speed) {
        float k = 1f - (float) Math.exp(-speed * deltaSeconds);
        float v = current + (target - current) * k;
        return Math.abs(target - v) < 0.001f ? target : v;
    }

    /** Значення, яке плавно прямує до цілі (смужка HP, ширина плашки тощо). */
    public static final class Smooth {
        private float value;
        private final float speed;

        public Smooth(float initial, float speed) {
            this.value = initial;
            this.speed = speed;
        }

        public float update(float target) {
            value = approach(value, target, speed);
            return value;
        }

        public void set(float v) { value = v; }
        public float get() { return value; }
    }
}