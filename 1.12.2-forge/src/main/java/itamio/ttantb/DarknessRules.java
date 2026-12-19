package itamio.ttantb;

/** Pure math for smoke darkening; no Minecraft types so every variant shares it. */
public final class DarknessRules {
    public static final float DEFAULT_MAX_DARKENING_PERCENT = 70f;

    /** Raw JSON shape of ttantb.json; null fields mean "use the default". */
    public static final class RawConfig {
        public Boolean enabled = Boolean.TRUE;
        public Float max_darkening_percent = DEFAULT_MAX_DARKENING_PERCENT;
        public Float fire_radius = 3.5f;
        public Float rise_per_second = 0.15f;
        public Float decay_per_second = 0.02f;
        public Integer refresh_millis = 250;
        public Integer max_tracked_blocks = 200000;
    }

    private DarknessRules() {
    }

    public static RawConfig defaultConfig() {
        return new RawConfig();
    }

    /**
     * Darkening fraction for a burnt level in [0, 1]. While burning, darkening
     * grows linearly up to maxDarkening (70% by default), so a block that is
     * almost fully burnt is already ~70% grey; once fully burnt (level 1) it is
     * 100% black. The level builds up over time while fire is nearby instead of
     * being capped at the current fire intensity.
     */
    public static float darkening(float burntLevel, float maxDarkening) {
        if (burntLevel <= 0f || maxDarkening <= 0f) {
            return 0f;
        }
        if (burntLevel >= 1f) {
            return 1f;
        }
        return Math.min(maxDarkening, burntLevel * maxDarkening);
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
