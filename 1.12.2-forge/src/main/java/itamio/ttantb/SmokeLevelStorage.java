package itamio.ttantb;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Per-block smoke levels. A level rises toward the nearby-fire intensity and
 * decays once the fire is gone. Entries update lazily on access, so a position
 * is only probed for fire once per refresh interval, and fully decayed entries
 * are pruned.
 */
public final class SmokeLevelStorage {
    /** Source of the nearby fire intensity, probed only when an entry is stale. */
    public interface FireProbe {
        float fireIntensity();
    }

    private static final class Entry {
        float level;
        long updatedAt;

        Entry(long now) {
            this.level = 0f;
            this.updatedAt = now;
        }
    }

    private final Map<Long, Entry> levels = new HashMap<>();

    public int size() {
        return levels.size();
    }

    /** Updates and returns the smoke level [0, 1] for a position. */
    public float smokeAt(long posKey, FireProbe probe, long nowMillis) {
        Entry entry = levels.get(posKey);
        if (entry == null) {
            entry = new Entry(nowMillis);
            levels.put(posKey, entry);
        }
        long elapsed = nowMillis - entry.updatedAt;
        if (elapsed >= TTANTBConfig.refreshMillis()) {
            float target = DarknessRules.clamp(probe.fireIntensity(), 0f, 1f);
            float seconds = elapsed / 1000f;
            float delta = (target > entry.level ? TTANTBConfig.risePerSecond() : -TTANTBConfig.decayPerSecond()) * seconds;
            entry.level = DarknessRules.clamp(entry.level + delta, 0f, 1f);
            if (target > entry.level) {
                entry.level = Math.min(target, entry.level);
            }
            entry.updatedAt = nowMillis;
        }
        return entry.level;
    }

    /** Drops fully decayed entries and hard-caps the map size. */
    public void prune(long nowMillis, int maxTracked) {
        Iterator<Map.Entry<Long, Entry>> it = levels.entrySet().iterator();
        while (it.hasNext()) {
            Entry e = it.next().getValue();
            if (e.level <= 0.001f && nowMillis - e.updatedAt > 30_000L) {
                it.remove();
            }
        }
        if (levels.size() > maxTracked) {
            levels.clear();
        }
    }
}
