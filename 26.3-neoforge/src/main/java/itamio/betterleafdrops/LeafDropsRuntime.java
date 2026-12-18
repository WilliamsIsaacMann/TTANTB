package itamio.betterleafdrops;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Version glue between Minecraft's loot pipeline and the shared rules. */
public final class LeafDropsRuntime {
    private static final Predicate<String> SAPLING = new Predicate<String>() {
        @Override
        public boolean test(String id) {
            return id.endsWith("_sapling")
                    || id.equals("minecraft:mangrove_propagule")
                    || id.equals("minecraft:azalea")
                    || id.equals("minecraft:flowering_azalea");
        }
    };

    private LeafDropsRuntime() {
    }

    /**
     * Post-processes vanilla-generated drops for a leaf block.
     * Returns the same list instance when nothing applies.
     */
    public static List<ItemStack> transform(LootContext context, List<ItemStack> drops) {
        // 26.3's LootContext hides its LootParams behind a private field; the
        // GLM adapter only receives the context, so read it reflectively.
        try {
            java.lang.reflect.Field field = LootContext.class.getDeclaredField("params");
            field.setAccessible(true);
            Object params = field.get(context);
            if (params instanceof LootParams) {
                return transformParams((LootParams) params, drops);
            }
        } catch (Throwable ignored) {
        }
        return drops;
    }

    public static List<ItemStack> transformParams(LootParams params, List<ItemStack> drops) {
        if (!LeafDropsConfig.enabled() || drops == null || drops.isEmpty()) {
            return drops;
        }
        BlockState state = params.contextMap().has(LootContextParams.BLOCK_STATE)
                ? params.contextMap().get(LootContextParams.BLOCK_STATE) : null;
        if (state == null || !(state.getBlock() instanceof LeavesBlock)) {
            return drops;
        }
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        // Shears / silk touch produce the leaf block itself: leave those alone.
        for (ItemStack stack : drops) {
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(blockId)) {
                return drops;
            }
        }

        LeafDropRules.Cause cause;
        if (params.contextMap().has(LootContextParams.THIS_ENTITY)
                && params.contextMap().get(LootContextParams.THIS_ENTITY) instanceof Player) {
            cause = LeafDropRules.Cause.PLAYER_BREAK;
        } else if (params.contextMap().has(LootContextParams.TOOL)) {
            cause = LeafDropRules.Cause.OTHER;
        } else {
            cause = LeafDropRules.Cause.NATURAL_DECAY;
        }

        List<String> tags = new ArrayList<String>();
        if (state.is(BlockTags.LEAVES)) {
            tags.add("#minecraft:leaves");
        }

        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(LeafDropsConfig.get(), blockId, tags);
        if (!rule.applies(cause)) {
            return drops;
        }

        net.minecraft.util.RandomSource random = params.getLevel().getRandom();
        List<ItemStack> out = new ArrayList<ItemStack>();
        for (final ItemStack stack : drops) {
            if (stack.isEmpty()) {
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!LeafDropRules.isAllowed(id, rule.allowedDrops, SAPLING)) {
                continue;
            }
            double multiplier = LeafDropRules.multiplierFor(id, rule.multipliers, SAPLING);
            int count = LeafDropRules.scaledCount(stack.getCount(), multiplier, new LeafDropRules.Chance() {
                @Override
                public double nextDouble() {
                    return random.nextDouble();
                }
            });
            while (count > 0) {
                int n = Math.min(count, stack.getMaxStackSize());
                ItemStack copy = stack.copy();
                copy.setCount(n);
                out.add(copy);
                count -= n;
            }
        }
        return out;
    }
}
