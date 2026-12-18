package itamio.betterleafdrops;

import net.minecraft.block.BlockLeaves;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * 1.12.2 adapter: vanilla computes its leaf drops, this event transforms the
 * resulting list (multipliers, allow-list, stack splitting).
 */
public class LeafDropsHandler {
    private static final Predicate<String> SAPLING = new Predicate<String>() {
        @Override
        public boolean test(String id) {
            return id.endsWith("_sapling") || id.equals("minecraft:sapling");
        }
    };

    @SubscribeEvent
    public void onHarvest(BlockEvent.HarvestDropsEvent event) {
        if (!LeafDropsConfig.enabled()) {
            return;
        }
        if (!(event.getState().getBlock() instanceof BlockLeaves)) {
            return;
        }
        List<ItemStack> drops = event.getDrops();
        if (drops == null || drops.isEmpty()) {
            return;
        }
        ResourceLocation blockName = event.getState().getBlock().getRegistryName();
        if (blockName == null) {
            return;
        }
        String blockId = blockName.toString();
        for (ItemStack stack : drops) {
            // shears / silk touch produce the leaf block itself: leave those alone
            if (!stack.isEmpty() && stack.getItem().getRegistryName() != null
                    && stack.getItem().getRegistryName().toString().equals(blockId)) {
                return;
            }
        }

        LeafDropRules.Cause cause = event.getHarvester() != null
                ? LeafDropRules.Cause.PLAYER_BREAK : LeafDropRules.Cause.NATURAL_DECAY;
        LeafDropRules.EffectiveRule rule = LeafDropRules.resolve(
                LeafDropsConfig.get(), blockId, Collections.<String>emptyList());
        if (!rule.applies(cause)) {
            return;
        }

        List<ItemStack> out = new ArrayList<ItemStack>();
        for (ItemStack stack : drops) {
            if (stack.isEmpty() || stack.getItem().getRegistryName() == null) {
                continue;
            }
            String id = stack.getItem().getRegistryName().toString();
            if (!LeafDropRules.isAllowed(id, rule.allowedDrops, SAPLING)) {
                continue;
            }
            double multiplier = LeafDropRules.multiplierFor(id, rule.multipliers, SAPLING);
            int count = LeafDropRules.scaledCount(stack.getCount(), multiplier, new LeafDropRules.Chance() {
                @Override
                public double nextDouble() {
                    return Math.random();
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
        drops.clear();
        drops.addAll(out);
    }
}
