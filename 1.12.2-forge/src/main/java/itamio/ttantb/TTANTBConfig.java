package itamio.ttantb;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and saves ttantb.json. The active config is an immutable snapshot
 * swapped atomically on reload; invalid files leave the old one.
 */
public final class TTANTBConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile DarknessRules.RawConfig current = DarknessRules.defaultConfig();

    private TTANTBConfig() {
    }

    public static DarknessRules.RawConfig get() {
        return current;
    }

    public static boolean enabled() {
        DarknessRules.RawConfig cfg = current;
        return cfg.enabled == null || cfg.enabled.booleanValue();
    }

    public static float maxDarkening() {
        DarknessRules.RawConfig cfg = current;
        float pct = cfg.max_darkening_percent == null
                ? DarknessRules.DEFAULT_MAX_DARKENING_PERCENT : cfg.max_darkening_percent;
        return DarknessRules.clamp(pct / 100f, 0f, 1f);
    }

    public static double fireRadius() {
        DarknessRules.RawConfig cfg = current;
        return cfg.fire_radius == null ? 3.5 : Math.max(0.5, cfg.fire_radius);
    }

    public static float risePerSecond() {
        DarknessRules.RawConfig cfg = current;
        return cfg.rise_per_second == null ? 0.15f : Math.max(0.01f, cfg.rise_per_second);
    }

    public static float decayPerSecond() {
        DarknessRules.RawConfig cfg = current;
        return cfg.decay_per_second == null ? 0.02f : Math.max(0f, cfg.decay_per_second);
    }

    public static long refreshMillis() {
        DarknessRules.RawConfig cfg = current;
        int ms = cfg.refresh_millis == null ? 250 : cfg.refresh_millis;
        return Math.max(16, ms);
    }

    public static int maxTrackedBlocks() {
        DarknessRules.RawConfig cfg = current;
        return cfg.max_tracked_blocks == null ? 200000 : Math.max(1024, cfg.max_tracked_blocks);
    }

    /** Reads path, writing the default file first when it does not exist. */
    public static void load(Path path) {
        try {
            if (!Files.exists(path)) {
                save(path);
                return;
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                DarknessRules.RawConfig cfg = GSON.fromJson(reader, DarknessRules.RawConfig.class);
                if (cfg != null) {
                    current = cfg;
                }
            }
        } catch (Exception e) {
            System.err.println("[Things That Are Near Fire Turn Black] could not read " + path + ": " + e);
        }
    }

    public static void save(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(DarknessRules.defaultConfig(), writer);
        }
    }
}
