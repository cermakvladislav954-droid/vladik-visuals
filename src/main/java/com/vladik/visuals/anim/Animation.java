package com.vladik.visuals.anim;

/**
 * Часова анімація числа. Використання:
 *   anim.run(1.0);        // задати ціль
 *   double v = anim.get(); // брати значення кожен кадр
 */
public class Animation {
    private final Easing easing;
    private final long durationMs;

    private double from;
    private double to;
    private long startNanos;
    private boolean running;

    public Animation(Easing easing, long durationMs) {
        this.easing = easing;
        this.durationMs = Math.max(1, durationMs);
    }

    public Animation(Easing easing, long durationMs, double initial) {
        this(easing, durationMs);
        this.from = initial;
        this.to = initial;
    }

    /** Запустити анімацію до нового значення. Якщо ціль та сама, нічого не робить. */
    public void run(double target) {
        if (target == to) return;
        from = get();
        to = target;
        startNanos = System.nanoTime();
        running = true;
    }

    /** Миттєво виставити значення без анімації. */
    public void set(double value) {
        from = value;
        to = value;
        running = false;
    }

    public double get() {
        if (!running) return to;
        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;
        double progress = elapsedMs / durationMs;
        if (progress >= 1.0) {
            running = false;
            from = to;
            return to;
        }
        return from + (to - from) * easing.apply(progress);
    }

    public float getFloat() {
        return (float) get();
    }

    public boolean isDone() {
        return !running;
    }

    public double getTarget() {
        return to;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public Easing getEasing() {
        return easing;
    }

    public void setDurationMs(long durationMs) {
        // Can't change final field, but we can note the new duration for future runs
        // This is a limitation - we'll handle it in the module by creating new animations
    }
}
