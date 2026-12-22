package com.foxzeringc.client.ui.render;

public final class AnimationUtil {

    public static final float MAX_DT_SECONDS = 0.05f;

    private AnimationUtil() {
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float easeOutCubic(float t) {
        float clamped = clamp(t, 0.0f, 1.0f);
        float inv = 1.0f - clamped;
        return 1.0f - inv * inv * inv;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static int lerpColor(int argb1, int argb2, float t) {
        float clamped = clamp(t, 0.0f, 1.0f);
        int a1 = (argb1 >>> 24) & 0xFF;
        int r1 = (argb1 >>> 16) & 0xFF;
        int g1 = (argb1 >>> 8) & 0xFF;
        int b1 = argb1 & 0xFF;

        int a2 = (argb2 >>> 24) & 0xFF;
        int r2 = (argb2 >>> 16) & 0xFF;
        int g2 = (argb2 >>> 8) & 0xFF;
        int b2 = argb2 & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * clamped);
        int r = Math.round(r1 + (r2 - r1) * clamped);
        int g = Math.round(g1 + (g2 - g1) * clamped);
        int b = Math.round(b1 + (b2 - b1) * clamped);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static final class FrameTimer {
        private long lastNanos;
        private float lastDt;

        public FrameTimer() {
            this.lastNanos = 0L;
            this.lastDt = 0.0f;
        }

        public float tick() {
            long now = System.nanoTime();
            if (lastNanos == 0L) {
                lastNanos = now;
                lastDt = 0.0f;
                return 0.0f;
            }
            float rawDt = (now - lastNanos) * 1.0e-9f;
            lastNanos = now;
            lastDt = clamp(rawDt, 0.0f, MAX_DT_SECONDS);
            return lastDt;
        }

        public float getDt() {
            return lastDt;
        }

        public void reset() {
            lastNanos = 0L;
            lastDt = 0.0f;
        }
    }

    public static final class SmoothValue {
        private float startValue;
        private float current;
        private float target;
        private float durationMs;
        private float elapsedMs;

        public SmoothValue(float initialValue, float durationMs) {
            this.startValue = initialValue;
            this.current = initialValue;
            this.target = initialValue;
            this.durationMs = Math.max(0.0f, durationMs);
            this.elapsedMs = this.durationMs;
        }

        public SmoothValue(float initialValue) {
            this(initialValue, 120.0f);
        }

        public void setTarget(float newTarget) {
            if (Float.compare(newTarget, this.target) == 0) {
                return;
            }
            this.startValue = this.current;
            this.target = newTarget;
            if (this.durationMs <= 0.0f) {
                this.current = newTarget;
                this.elapsedMs = this.durationMs;
            } else {
                this.elapsedMs = 0.0f;
            }
        }

        public void snap(float value) {
            this.startValue = value;
            this.current = value;
            this.target = value;
            this.elapsedMs = this.durationMs;
        }

        public float update(float dtSeconds) {
            if (Float.compare(current, target) == 0 || elapsedMs >= durationMs) {
                current = target;
                return current;
            }
            elapsedMs += Math.max(0.0f, dtSeconds) * 1000.0f;
            float progress = durationMs > 0.0f ? clamp(elapsedMs / durationMs, 0.0f, 1.0f) : 1.0f;
            current = lerp(startValue, target, easeOutCubic(progress));
            if (progress >= 1.0f) {
                current = target;
            }
            return current;
        }

        public float get() {
            return current;
        }

        public float getTarget() {
            return target;
        }

        public float getDurationMs() {
            return durationMs;
        }

        public void setDurationMs(float durationMs) {
            this.durationMs = Math.max(0.0f, durationMs);
        }

        public boolean isAnimating() {
            return Float.compare(current, target) != 0 && elapsedMs < durationMs;
        }
    }

    public static final class KineticScroller {
        private float offset;
        private float velocity;
        private float maxScroll;
        private float damping;
        private float wheelStep;

        public KineticScroller() {
            this(10.0f, 42.0f);
        }

        public KineticScroller(float damping, float wheelStep) {
            this.damping = Math.max(1.0f, damping);
            this.wheelStep = Math.max(1.0f, wheelStep);
        }

        public void onWheel(double verticalDelta) {
            this.velocity -= (float) verticalDelta * wheelStep * damping;
        }

        public void addImpulse(float pixelDelta) {
            this.velocity += pixelDelta * damping;
        }

        public void update(float dtSeconds) {
            float dt = Math.max(0.0f, dtSeconds);
            if (Math.abs(velocity) > 0.5f) {
                offset += velocity * dt;
                velocity *= (float) Math.exp(-damping * dt);
            } else {
                velocity = 0.0f;
            }
            clampOffset();
        }

        public void setMaxScroll(float maxScroll) {
            this.maxScroll = Math.max(0.0f, maxScroll);
            clampOffset();
        }

        public float getMaxScroll() {
            return maxScroll;
        }

        public float getOffset() {
            return offset;
        }

        public void setOffset(float offset) {
            this.offset = offset;
            this.velocity = 0.0f;
            clampOffset();
        }

        public void reset() {
            this.offset = 0.0f;
            this.velocity = 0.0f;
        }

        private void clampOffset() {
            if (offset < 0.0f) {
                offset = 0.0f;
                velocity = 0.0f;
            } else if (offset > maxScroll) {
                offset = maxScroll;
                velocity = 0.0f;
            }
        }
    }
}
