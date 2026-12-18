package itamio.betterleafdrops;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

/**
 * 1.21.1 Forge adapter: a global loot modifier that post-processes every
 * generated loot list; the shared runtime filters it down to leaf blocks.
 */
public class LeafDropsModifier extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    BetterLeafDropsMod.MODID);
    public static final Supplier<MapCodec<? extends IGlobalLootModifier>> SERIALIZER =
            SERIALIZERS.register("leaf_drops", () -> LeafDropsModifier.CODEC);

    public static final MapCodec<LeafDropsModifier> CODEC = RecordCodecBuilder.mapCodec(
            inst -> codecStart(inst).apply(inst, LeafDropsModifier::new));

    public LeafDropsModifier(LootItemCondition[] conditions) {
        super(conditions);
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
