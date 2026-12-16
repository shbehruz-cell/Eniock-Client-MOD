package dev.smoothmenus.anim;

/** Easing curves. Input and output are in 0..1 (BACK may overshoot slightly). */
public enum Easing {
    LINEAR("linear"),
    EASE_OUT_SINE("ease_out_sine"),
    EASE_OUT_CUBIC("ease_out_cubic"),
    EASE_OUT_QUART("ease_out_quart"),
    EASE_OUT_EXPO("ease_out_expo"),
    EASE_OUT_BACK("ease_out_back"),
    EASE_IN_OUT_CUBIC("ease_in_out_cubic");

    public final String key;

    Easing(String key) {
        this.key = key;
    }

    public float apply(float t) {
        t = Math.clamp(t, 0f, 1f);
        return switch (this) {
            case LINEAR -> t;
            case EASE_OUT_SINE -> (float) Math.sin(t * Math.PI / 2);
            case EASE_OUT_CUBIC -> 1 - cube(1 - t);
            case EASE_OUT_QUART -> 1 - cube(1 - t) * (1 - t);
            case EASE_OUT_EXPO -> t >= 1 ? 1 : 1 - (float) Math.pow(2, -10 * t);
            case EASE_OUT_BACK -> {
                float c1 = 1.70158f, c3 = c1 + 1;
                yield 1 + c3 * cube(t - 1) + c1 * (t - 1) * (t - 1);
            }
            case EASE_IN_OUT_CUBIC -> t < 0.5f ? 4 * cube(t) : 1 - cube(-2 * t + 2) / 2;
        };
    }

    private static float cube(float x) {
        return x * x * x;
    }
}
