package itamio.ttantb.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import itamio.ttantb.DarkeningVertexConsumer;
import itamio.ttantb.DarknessRules;
import itamio.ttantb.TTANTBRuntime;
import net.minecraft.client.renderer.block.BlockModelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Shades block quads by the smoke level at the rendered position. */
@Mixin(BlockModelRenderer.class)
public class BlockModelRendererMixin {

    @ModifyVariable(
            method = "renderModel(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JI)Z",
            at = @At("HEAD"),
            argsOnly = true
    )
    private VertexConsumer ttantb$darken(VertexConsumer consumer, BlockPos pos) {
        float darkening = TTANTBRuntime.darkeningAt(pos);
        return darkening > 0f ? new DarkeningVertexConsumer(consumer, DarknessRules.shade(darkening)) : consumer;
    }
}
