package itamio.ttantb;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Per-block smoke levels. A level builds up while any fire is nearby - the
 * closer the fire, the faster it rises - and slowly decays once the fire is
 * gone, so scorch marks are retained. Entries update lazily on access, so a
 * position is only probed for fire once per refresh interval, and fully
 * decayed entries are pruned. Over capacity, the least burnt entries are
 * evicted so the strongest values survive.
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
            float exposure = DarknessRules.clamp(probe.fireIntensity(), 0f, 1f);
            float seconds = elapsed / 1000f;
            if (exposure > 0f) {
                // Build up toward fully black: the intensity sets the speed, not the cap.
                entry.level = DarknessRules.clamp(
                        entry.level + TTANTBConfig.risePerSecond() * exposure * seconds, 0f, 1f);
            } else {
                entry.level = DarknessRules.clamp(
                        entry.level - TTANTBConfig.decayPerSecond() * seconds, 0f, 1f);
            }
            entry.updatedAt = nowMillis;
        }
        return entry.level;
    }

    /** Drops fully decayed entries and evicts the least burnt ones over capacity. */
    public void prune(long nowMillis, int maxTracked) {
        Iterator<Map.Entry<Long, Entry>> it = levels.entrySet().iterator();
        while (it.hasNext()) {
            Entry e = it.next().getValue();
            if (e.level <= 0.001f && nowMillis - e.updatedAt > 30_000L) {
                it.remove();
            }
        }
        if (levels.size() > maxTracked) {
            // Evict the least burnt entries instead of wiping every accumulated value.
            List<Map.Entry<Long, Entry>> entries = new ArrayList<>(levels.entrySet());
            entries.sort((a, b) -> Float.compare(a.getValue().level, b.getValue().level));
            int excess = levels.size() - maxTracked;
            for (int i = 0; i < excess; i++) {
                levels.remove(entries.get(i).getKey());
            }
        }
    }
}
