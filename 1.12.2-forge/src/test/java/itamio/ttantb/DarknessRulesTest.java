package itamio.ttantb;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DarknessRulesTest {

    @Test
    void darkeningScalesWithSmokeAndCapsAtMax() {
        assertEquals(0f, DarknessRules.darkening(0f, 0.7f), 1e-6);
        assertEquals(0.35f, DarknessRules.darkening(0.5f, 0.7f), 1e-6);
        assertEquals(0.7f, DarknessRules.darkening(0.99f, 0.7f), 0.01);
        assertEquals(1f, DarknessRules.darkening(1f, 0.7f), 1e-6);
        assertEquals(0f, DarknessRules.darkening(1f, 0f), 1e-6);
    }

    @Test
    void fireIntensityFallsOffWithDistance() {
        assertEquals(1f, DarknessRules.fireIntensity(0.0, 4.0), 1e-6);
        assertEquals(0.25f, DarknessRules.fireIntensity(2.0, 4.0), 1e-6);
        assertEquals(0f, DarknessRules.fireIntensity(4.0, 4.0), 1e-6);
        assertEquals(0f, DarknessRules.fireIntensity(9.0, 4.0), 1e-6);
    }

    @Test
    void shadeIsOneMinusDarkening() {
        assertEquals(1f, DarknessRules.shade(0f), 1e-6);
        assertEquals(0.3f, DarknessRules.shade(0.7f), 1e-6);
    }

    @Test
    void smokeLevelsBuildUpPastTheCurrentIntensityAndDecaySlowly() {
        SmokeLevelStorage storage = new SmokeLevelStorage();
        long t0 = 1_000_000L;
        StorageProbe probe = new StorageProbe(1f);
        float first = storage.smokeAt(42L, probe, t0);
        assertEquals(0f, first, 1e-6);
        float later = storage.smokeAt(42L, probe, t0 + 1000L);
        assertEquals(Math.min(1f, TTANTBConfig.risePerSecond()), later, 1e-4);
        // Weak fire keeps building up past its own intensity; the old model capped there.
        probe.value = 0.2f;
        float tenSeconds = storage.smokeAt(42L, probe, t0 + 11_000L);
        assertTrue(tenSeconds > 0.2f);
        probe.value = 0f;
        float decayed = storage.smokeAt(42L, probe, t0 + 12_000L);
        assertEquals(tenSeconds - TTANTBConfig.decayPerSecond(), decayed, 1e-4);
    }

    @Test
    void pruneEvictsTheLeastBurntInsteadOfWipingEverything() {
        SmokeLevelStorage storage = new SmokeLevelStorage();
        long t0 = 1_000_000L;
        storage.smokeAt(1L, new StorageProbe(1f), t0);
        storage.smokeAt(1L, new StorageProbe(1f), t0 + 1000L);
        storage.smokeAt(2L, new StorageProbe(0.5f), t0);
        storage.smokeAt(2L, new StorageProbe(0.5f), t0 + 1000L);
        storage.smokeAt(3L, new StorageProbe(0.2f), t0);
        storage.prune(t0 + 1000L, 2);
        assertEquals(2, storage.size());
    }

    private static final class StorageProbe implements SmokeLevelStorage.FireProbe {
        float value;

        StorageProbe(float value) {
            this.value = value;
        }

        @Override
        public float fireIntensity() {
            return value;
        }
    }
}
