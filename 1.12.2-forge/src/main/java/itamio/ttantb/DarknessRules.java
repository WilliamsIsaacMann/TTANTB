package itamio.ttantb;

/** Pure math for smoke darkening; no Minecraft types so every variant shares it. */
public final class DarknessRules {
    public static final float DEFAULT_MAX_DARKENING_PERCENT = 70f;

    /** Raw JSON shape of ttantb.json; null fields mean "use the default". */
    public static final class RawConfig {
        public Boolean enabled = Boolean.TRUE;
        public Float max_darkening_percent = DEFAULT_MAX_DARKENING_PERCENT;
        public Float fire_radius = 3.5f;
        public Float rise_per_second = 1.5f;
        public Float decay_per_second = 0.4f;
        public Integer refresh_millis = 250;
        public Integer max_tracked_blocks = 200000;
    }

    private DarknessRules() {
    }

    public static RawConfig defaultConfig() {
        return new RawConfig();
    }

    /** Darkening fraction in [0, maxDarkening] for a smoke level in [0, 1]. */
    public static float darkening(float smokeLevel, float maxDarkening) {
        if (smokeLevel <= 0f || maxDarkening <= 0f) {
            return 0f;
        }
        float level = Math.min(1f, smokeLevel);
        return Math.min(maxDarkening, level * maxDarkening);
    }

    /** Fire proximity intensity in [0, 1]: 1 at the fire, 0 at the radius. */
    public static float fireIntensity(double distance, double radius) {
        if (radius <= 0.0 || distance >= radius) {
            return 0f;
        }
        double t = 1.0 - distance / radius;
        return (float) (t * t);
    }

    /** Colour multiplier for a darkening fraction. */
    public static float shade(float darkening) {
        return Math.max(0f, 1f - darkening);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
