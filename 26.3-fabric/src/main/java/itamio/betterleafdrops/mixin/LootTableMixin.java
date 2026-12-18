package itamio.betterleafdrops.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import itamio.betterleafdrops.LeafDropsRuntime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Post-processes generated loot for leaf blocks right before it is spawned. */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @Inject(
            method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void betterleafdrops$transform(LootParams params, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        ObjectArrayList<ItemStack> original = cir.getReturnValue();
        List<ItemStack> changed = LeafDropsRuntime.transformParams(params, original);
        if (changed != original) {
            cir.setReturnValue(new ObjectArrayList<ItemStack>(changed));
        }
    }
}
