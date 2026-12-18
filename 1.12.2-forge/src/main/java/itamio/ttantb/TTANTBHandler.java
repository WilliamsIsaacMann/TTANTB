package itamio.ttantb;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraft.init.Blocks;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Registers a per-position colour multiplier for blocks so that burning
 * darkens their pixels. BlockColors keeps ONE handler per block, so blocks
 * that already have a vanilla tint (grass, leaves, water...) are skipped -
 * registering for them would replace their colour and turn them grey.
 */
@SideOnly(Side.CLIENT)
public final class TTANTBHandler {
    /** Blocks with vanilla colour handlers in 1.12.2 - never override those. */
    private static final Set<Block> VANILLA_TINTED = new HashSet<>(Arrays.asList(
            Blocks.GRASS,
            Blocks.TALLGRASS,
            Blocks.DOUBLE_PLANT,
            Blocks.LEAVES,
            Blocks.VINE,
            Blocks.WATERLILY,
            Blocks.REEDS,
            Blocks.WATER,
            Blocks.FLOWING_WATER,
            Blocks.REDSTONE_WIRE,
            Blocks.PUMPKIN_STEM,
            Blocks.MELON_STEM
    ));

    private static final IBlockColor BURN_COLOR = new IBlockColor() {
        @Override
        public int colorMultiplier(net.minecraft.block.state.IBlockState state,
                                   net.minecraft.world.IBlockAccess world,
                                   net.minecraft.util.math.BlockPos pos, int tintIndex) {
            if (world == null || pos == null) {
                return -1;
            }
            float darkening = TTANTBRuntime.darkeningAt(pos);
            if (darkening <= 0f) {
                return -1;
            }
            int channel = (int) (DarknessRules.shade(darkening) * 255f);
            return (channel << 16) | (channel << 8) | channel;
        }
    };

    @SubscribeEvent
    public void onBlockColors(ColorHandlerEvent.Block event) {
        for (Block block : Block.REGISTRY) {
            if (!VANILLA_TINTED.contains(block)) {
                event.getBlockColors().registerBlockColorHandler(BURN_COLOR, block);
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            TTANTBRuntime.tick();
        }
    }
}
