package itamio.betterleafdrops;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Version-independent leaf drop rules: config model, rule resolution and
 * multiplier application with stochastic rounding.
 *
 * <p>No Minecraft classes are referenced here so the exact same file compiles
 * on every supported version and is unit-testable on its own.</p>
 */
public final class LeafDropRules {
    public static final String WILDCARD = "*";
    public static final String SAPLING_CATEGORY = "#saplings";
    public static final double MAX_MULTIPLIER = 100.0D;
    /** Hard cap per generated drop entry (the adapter splits stacks afterwards). */
    public static final int MAX_COUNT = 6400;

    public enum Cause { PLAYER_BREAK, NATURAL_DECAY, EXPLOSION, OTHER }

    private LeafDropRules() {
    }

    /** One generated drop entry. */
    public static final class Drop {
        public final String itemId;
        public final int count;

        public Drop(String itemId, int count) {
            this.itemId = itemId;
            this.count = count;
        }

        @Override
        public String toString() {
            return count + "x " + itemId;
        }
    }

    // ------------------------------------------------------------------ raw config (Gson target)

    /** Raw JSON shape of one rule (or the defaults block). Nulls mean "inherit". */
    public static class RawRule {
        public Map<String, Double> multipliers;
        public List<String> allowed_drops;
    }

    public static final class RawApplyTo {
        public Boolean player_break;
        public Boolean natural_decay;
        public Boolean explosion;
        public Boolean other;
    }

    public static final class RawDefaults extends RawRule {
        public RawApplyTo apply_to;
        public Boolean respect_silk_touch_and_shears;
    }

    public static final class RawConfig {
        public Integer schema_version;
        public Boolean enabled;
        public RawDefaults defaults;
        public Map<String, RawRule> rules;
    }

    // ------------------------------------------------------------------ resolved rule

    /** Fully resolved behaviour for one block. */
    public static final class EffectiveRule {
        public final Map<String, Double> multipliers;
        public final List<String> allowedDrops;
        public final Set<Cause> applyTo;
        public final boolean respectSilkTouchAndShears;

        EffectiveRule(Map<String, Double> multipliers, List<String> allowedDrops, Set<Cause> applyTo,
                      boolean respectSilkTouchAndShears) {
            this.multipliers = Collections.unmodifiableMap(multipliers);
            this.allowedDrops = Collections.unmodifiableList(allowedDrops);
            this.applyTo = Collections.unmodifiableSet(applyTo);
            this.respectSilkTouchAndShears = respectSilkTouchAndShears;
        }

        public boolean applies(Cause cause) {
            return applyTo.contains(cause);
        }
    }

    public static RawConfig defaultConfig() {
        RawConfig cfg = new RawConfig();
        cfg.schema_version = Integer.valueOf(1);
        cfg.enabled = Boolean.TRUE;
        RawDefaults def = new RawDefaults();
        def.multipliers = new LinkedHashMap<String, Double>();
        def.multipliers.put("minecraft:stick", Double.valueOf(1.0D));
        def.multipliers.put("minecraft:apple", Double.valueOf(1.0D));
        def.multipliers.put(SAPLING_CATEGORY, Double.valueOf(1.0D));
        def.allowed_drops = new ArrayList<String>();
        def.allowed_drops.add(WILDCARD);
        RawApplyTo apply = new RawApplyTo();
        apply.player_break = Boolean.TRUE;
        apply.natural_decay = Boolean.TRUE;
        apply.explosion = Boolean.FALSE;
        apply.other = Boolean.FALSE;
        def.apply_to = apply;
        def.respect_silk_touch_and_shears = Boolean.TRUE;
        cfg.defaults = def;
        cfg.rules = new LinkedHashMap<String, RawRule>();
        return cfg;
    }

    /**
     * Resolve the rule for a block: defaults, then every matching tag rule in
     * config order, then the exact block id rule. Later matches win per field.
     *
     * @param tags block tags as "#namespace:path" strings
     */
    public static EffectiveRule resolve(RawConfig cfg, String blockId, List<String> tags) {
        RawConfig base = cfg == null ? defaultConfig() : cfg;
        RawDefaults defaults = base.defaults != null ? base.defaults : defaultConfig().defaults;

        Map<String, Double> multipliers = new LinkedHashMap<String, Double>();
        List<String> allowed = defaults.allowed_drops;
        Map<String, Boolean> applyTo = new LinkedHashMap<String, Boolean>();
        boolean respect = defaults.respect_silk_touch_and_shears == null
                || defaults.respect_silk_touch_and_shears.booleanValue();

        if (defaults.multipliers != null) {
            for (Map.Entry<String, Double> m : defaults.multipliers.entrySet()) {
                if (m.getValue() != null) {
                    multipliers.put(m.getKey(), Double.valueOf(clampMultiplier(m.getValue().doubleValue())));
                }
            }
        }
        if (defaults.apply_to != null) {
            if (defaults.apply_to.player_break != null) {
                applyTo.put("player_break", defaults.apply_to.player_break);
            }
            if (defaults.apply_to.natural_decay != null) {
                applyTo.put("natural_decay", defaults.apply_to.natural_decay);
            }
            if (defaults.apply_to.explosion != null) {
                applyTo.put("explosion", defaults.apply_to.explosion);
            }
            if (defaults.apply_to.other != null) {
                applyTo.put("other", defaults.apply_to.other);
            }
        }

        if (base.rules != null) {
            for (Map.Entry<String, RawRule> e : base.rules.entrySet()) {
                String key = e.getKey();
                boolean match = key.equals(blockId)
                        || (key.startsWith("#") && tags.contains(key));
                RawRule r = e.getValue();
                if (!match || r == null) {
                    continue;
                }
                if (r.multipliers != null) {
                    for (Map.Entry<String, Double> m : r.multipliers.entrySet()) {
                        if (m.getValue() != null) {
                            multipliers.put(m.getKey(), Double.valueOf(clampMultiplier(m.getValue().doubleValue())));
                        }
                    }
                }
                if (r.allowed_drops != null) {
                    allowed = r.allowed_drops;
                }
            }
        }

        Set<Cause> causes = new LinkedHashSet<Cause>();
        if (flag(applyTo, "player_break", true)) {
            causes.add(Cause.PLAYER_BREAK);
        }
        if (flag(applyTo, "natural_decay", true)) {
            causes.add(Cause.NATURAL_DECAY);
        }
        if (flag(applyTo, "explosion", false)) {
            causes.add(Cause.EXPLOSION);
        }
        if (flag(applyTo, "other", false)) {
            causes.add(Cause.OTHER);
        }

        List<String> allowedFinal = allowed == null
                ? Collections.singletonList(WILDCARD) : allowed;
        return new EffectiveRule(multipliers, allowedFinal, causes, respect);
    }

    private static boolean flag(Map<String, Boolean> map, String key, boolean fallback) {
        Boolean value = map.get(key);
        return value == null ? fallback : value.booleanValue();
    }

    public static double clampMultiplier(double value) {
        if (Double.isNaN(value) || value < 0.0D) {
            return 0.0D;
        }
        return Math.min(value, MAX_MULTIPLIER);
    }

    /** True when the item is allowed by the rule's allowed_drops list. */
    public static boolean isAllowed(String itemId, List<String> allowed, Predicate<String> isSapling) {
        if (allowed == null || allowed.isEmpty()) {
            return false;
        }
        for (String entry : allowed) {
            if (WILDCARD.equals(entry) || entry.equals(itemId)) {
                return true;
            }
            if (SAPLING_CATEGORY.equals(entry) && isSapling.test(itemId)) {
                return true;
            }
        }
        return false;
    }

    /** Multiplier for an item: exact id, then the sapling category, then 1.0. */
    public static double multiplierFor(String itemId, Map<String, Double> multipliers, Predicate<String> isSapling) {
        Double exact = multipliers.get(itemId);
        if (exact != null) {
            return clampMultiplier(exact.doubleValue());
        }
        Double category = multipliers.get(SAPLING_CATEGORY);
        if (category != null && isSapling.test(itemId)) {
            return clampMultiplier(category.doubleValue());
        }
        return 1.0D;
    }

    /** Source of randomness, so the core stays free of Minecraft types. */
    public interface Chance {
        double nextDouble();
    }

    /** Stochastic rounding: 1.5x on one item means 1 or 2 with equal odds. */
    public static int scaledCount(int vanillaCount, double multiplier, Chance chance) {
        double scaled = vanillaCount * multiplier;
        int count = (int) Math.floor(scaled);
        if (chance.nextDouble() < (scaled - count)) {
            count++;
        }
        return Math.max(0, Math.min(count, MAX_COUNT));
    }

    /**
     * Apply allow-list and multipliers to vanilla-generated drops.
     * Uses stochastic rounding so 1.5x on one item means 1 or 2 with equal odds.
     */
    public static List<Drop> transform(List<Drop> vanillaDrops, EffectiveRule rule,
                                       Predicate<String> isSapling, final Random random) {
        return transform(vanillaDrops, rule, isSapling, new Chance() {
            @Override
            public double nextDouble() {
                return random.nextDouble();
            }
        });
    }

    public static List<Drop> transform(List<Drop> vanillaDrops, EffectiveRule rule,
                                       Predicate<String> isSapling, Chance chance) {
        List<Drop> out = new ArrayList<Drop>();
        if (vanillaDrops == null) {
            return out;
        }
        for (Drop drop : vanillaDrops) {
            if (drop == null || drop.count <= 0) {
                continue;
            }
            if (!isAllowed(drop.itemId, rule.allowedDrops, isSapling)) {
                continue;
            }
            double multiplier = multiplierFor(drop.itemId, rule.multipliers, isSapling);
            int count = scaledCount(drop.count, multiplier, chance);
            if (count <= 0) {
                continue;
            }
            out.add(new Drop(drop.itemId, count));
        }
        return out;
    }
}
