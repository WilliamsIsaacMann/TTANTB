package itamio.betterleafdrops;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeafDropRulesTest {
    private static final Predicate<String> SAPLING = id -> id.endsWith("_sapling");
    private static final List<String> NO_TAGS = Collections.emptyList();

    private static List<LeafDropRules.Drop> vanilla() {
        return new ArrayList<>(Arrays.asList(
                new LeafDropRules.Drop("minecraft:oak_sapling", 1),
                new LeafDropRules.Drop("minecraft:stick", 2),
                new LeafDropRules.Drop("minecraft:apple", 1)));
    }

    @Test
    void defaultConfigIsVanilla() {
        LeafDropRules.EffectiveRule rule =
                LeafDropRules.resolve(LeafDropRules.defaultConfig(), "minecraft:oak_leaves", NO_TAGS);
        List<LeafDropRules.Drop> out = LeafDropRules.transform(vanilla(), rule, SAPLING, new Random(1));
        assertEquals(3, out.size());
        assertEquals(1, countOf(out, "minecraft:oak_sapling"));
        assertEquals(2, countOf(out, "minecraft:stick"));
        assertEquals(1, countOf(out, "minecraft:apple"));
    }

    @Test
    void multiplierDoubles() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        cfg.defaults.multipliers.put("minecraft:stick", 2.0);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:oak_leaves", NO_TAGS);
        List<LeafDropRules.Drop> out = LeafDropRules.transform(vanilla(), rule, SAPLING, new Random(2));
        assertEquals(4, countOf(out, "minecraft:stick"));
    }

    @Test
    void zeroRemoves() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        cfg.defaults.multipliers.put("minecraft:apple", 0.0);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:oak_leaves", NO_TAGS);
        List<LeafDropRules.Drop> out = LeafDropRules.transform(vanilla(), rule, SAPLING, new Random(3));
        assertEquals(0, countOf(out, "minecraft:apple"));
        assertEquals(0, out.stream().filter(d -> d.itemId.equals("minecraft:apple")).count());
    }

    @Test
    void halfMultiplierIsStochasticNotTruncated() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        cfg.defaults.multipliers.put("minecraft:stick", 0.5);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:oak_leaves", NO_TAGS);
        Random random = new Random(4);
        int total = 0;
        for (int i = 0; i < 2000; i++) {
            total += countOf(LeafDropRules.transform(vanilla(), rule, SAPLING, random), "minecraft:stick");
        }
        // 2 sticks * 0.5 = 1 expected per roll
        assertTrue(total > 1800 && total < 2200, "expected ~2000, got " + total);
    }

    @Test
    void perLeafRuleOverridesDefaults() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        LeafDropRules.RawRule oak = new LeafDropRules.RawRule();
        oak.multipliers = new LinkedHashMap<>();
        oak.multipliers.put("minecraft:apple", 3.0);
        oak.allowed_drops = Arrays.asList("minecraft:apple");
        cfg.rules.put("minecraft:oak_leaves", oak);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:oak_leaves", NO_TAGS);
        List<LeafDropRules.Drop> out = LeafDropRules.transform(vanilla(), rule, SAPLING, new Random(5));
        assertEquals(1, out.size());
        assertEquals(3, countOf(out, "minecraft:apple"));
    }

    @Test
    void rulesInheritUnspecifiedFields() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        cfg.defaults.multipliers.put("minecraft:stick", 2.0);
        LeafDropRules.RawRule birch = new LeafDropRules.RawRule();
        birch.multipliers = new LinkedHashMap<>();
        birch.multipliers.put("minecraft:birch_sapling", 4.0);
        cfg.rules.put("minecraft:birch_leaves", birch);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:birch_leaves", NO_TAGS);
        assertEquals(Double.valueOf(2.0), rule.multipliers.get("minecraft:stick"));
        assertEquals(Double.valueOf(4.0), rule.multipliers.get("minecraft:birch_sapling"));
    }

    @Test
    void tagRuleMatchesThenExactRuleWins() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        LeafDropRules.RawRule tag = new LeafDropRules.RawRule();
        tag.multipliers = new LinkedHashMap<>();
        tag.multipliers.put("minecraft:stick", 5.0);
        cfg.rules.put("#minecraft:leaves", tag);
        LeafDropRules.RawRule exact = new LeafDropRules.RawRule();
        exact.multipliers = new LinkedHashMap<>();
        exact.multipliers.put("minecraft:stick", 3.0);
        cfg.rules.put("minecraft:oak_leaves", exact);
        LeafDropRules.EffectiveRule matched = LeafDropRules.resolve(cfg, "minecraft:oak_leaves",
                Arrays.asList("#minecraft:leaves"));
        assertEquals(Double.valueOf(3.0), matched.multipliers.get("minecraft:stick"));
        LeafDropRules.EffectiveRule unmatched = LeafDropRules.resolve(cfg, "minecraft:oak_leaves", NO_TAGS);
        // no tag in context: the tag rule must not match, exact rule still applies
        assertEquals(Double.valueOf(3.0), unmatched.multipliers.get("minecraft:stick"));
    }

    @Test
    void saplingCategoryApplies() {
        LeafDropRules.RawConfig cfg = LeafDropRules.defaultConfig();
        cfg.defaults.multipliers.put(LeafDropRules.SAPLING_CATEGORY, 2.0);
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(cfg, "minecraft:jungle_leaves", NO_TAGS);
        List<LeafDropRules.Drop> out =
                LeafDropRules.transform(Collections.singletonList(new LeafDropRules.Drop("minecraft:jungle_sapling", 1)),
                        rule, SAPLING, new Random(6));
        assertEquals(2, out.get(0).count);
    }

    @Test
    void invalidMultiplierIsClamped() {
        assertEquals(0.0, LeafDropRules.clampMultiplier(-2.0), 0.0001);
        assertEquals(LeafDropRules.MAX_MULTIPLIER, LeafDropRules.clampMultiplier(1e9), 0.0001);
        assertEquals(1.5, LeafDropRules.clampMultiplier(1.5), 0.0001);
    }

    @Test
    void causeFilter() {
        LeafDropRules.EffectiveRule rule =
                LeafDropRules.resolve(LeafDropRules.defaultConfig(), "minecraft:oak_leaves", NO_TAGS);
        assertTrue(rule.applies(LeafDropRules.Cause.PLAYER_BREAK));
        assertTrue(rule.applies(LeafDropRules.Cause.NATURAL_DECAY));
        assertFalse(rule.applies(LeafDropRules.Cause.EXPLOSION));
    }

    private static int countOf(List<LeafDropRules.Drop> drops, String id) {
        int total = 0;
        for (LeafDropRules.Drop drop : drops) {
            if (drop.itemId.equals(id)) {
                total += drop.count;
            }
        }
        return total;
    }
}
