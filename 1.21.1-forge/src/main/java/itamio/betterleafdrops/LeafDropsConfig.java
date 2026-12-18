package itamio.betterleafdrops;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and saves betterleafdrops.json. The active config is an immutable
 * snapshot swapped atomically on reload; invalid files leave the old one.
 */
public final class LeafDropsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile LeafDropRules.RawConfig current = LeafDropRules.defaultConfig();

    private LeafDropsConfig() {
    }

    public static LeafDropRules.RawConfig get() {
        return current;
    }

    public static boolean enabled() {
        LeafDropRules.RawConfig cfg = current;
        return cfg.enabled == null || cfg.enabled.booleanValue();
    }

    /** Reads path, writing the default file first when it does not exist. */
    public static void load(Path path) {
        try {
            if (!Files.exists(path)) {
                save(path);
                return;
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                LeafDropRules.RawConfig cfg = GSON.fromJson(reader, LeafDropRules.RawConfig.class);
                if (cfg != null) {
                    current = cfg;
                }
            }
        } catch (Exception e) {
            System.err.println("[Better Leaf Drops] could not read " + path + ": " + e);
        }
    }

    public static void save(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(LeafDropRules.defaultConfig(), writer);
        }
    }
}
