package itamio.betterleafdrops;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * NeoForge 26.3 adapter: a global loot modifier that post-processes every
 * generated loot list; the shared runtime filters it down to leaf blocks.
 */
public class LeafDropsModifier extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    BetterLeafDropsMod.MODID);
    public static final Supplier<MapCodec<? extends IGlobalLootModifier>> SERIALIZER =
            SERIALIZERS.register("leaf_drops", () -> LeafDropsModifier.CODEC);

    public static final MapCodec<LeafDropsModifier> CODEC = RecordCodecBuilder.mapCodec(
            inst -> codecStart(inst).apply(inst, LeafDropsModifier::new));

    public LeafDropsModifier(Optional<Holder<LootItemCondition>> conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        List<ItemStack> changed = LeafDropsRuntime.transform(context, generatedLoot);
        return changed == generatedLoot ? generatedLoot : new ObjectArrayList<ItemStack>(changed);
    }
}
