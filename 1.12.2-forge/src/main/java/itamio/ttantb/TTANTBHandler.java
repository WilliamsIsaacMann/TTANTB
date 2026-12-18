package itamio.ttantb;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.color.IBlockColor;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Registers a per-position colour multiplier for every block so that smoke
 * darkens the block's pixels. Blocks whose vanilla colour handler claims a
 * tint index keep their vanilla tint there; every other quad is shaded.
 */
@SideOnly(Side.CLIENT)
public final class TTANTBHandler {
    private static final IBlockColor SMOKE_COLOR = new IBlockColor() {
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
            event.getBlockColors().registerBlockColorHandler(SMOKE_COLOR, block);
        }
    }
}
