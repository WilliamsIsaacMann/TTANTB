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
 * darkens their pixels. BlockColors keeps ONE handler per block, so for the
 * blocks that already have a vanilla tint (grass, leaves, water...) the
 * handler reproduces the vanilla biome tint and multiplies it by the burn
 * shade - grass stays green but turns black, instead of losing its tint.
 */
@SideOnly(Side.CLIENT)
public final class TTANTBHandler {
    /** Vanilla-tinted blocks whose tint we can reproduce, grouped by tint source. */
    private static final Set<Block> GRASS_TINTED = new HashSet<>(Arrays.asList(
            Blocks.GRASS,
            Blocks.TALLGRASS,
            Blocks.DOUBLE_PLANT,
            Blocks.REEDS,
            Blocks.WATERLILY
    ));

    private static final Set<Block> FOLIAGE_TINTED = new HashSet<>(Arrays.asList(
            Blocks.LEAVES,
            Blocks.VINE
    ));

    private static final Set<Block> WATER_TINTED = new HashSet<>(Arrays.asList(
            Blocks.WATER,
            Blocks.FLOWING_WATER
    ));

    /** Vanilla-tinted blocks whose exact tint we do not reproduce - leave their handler alone. */
    private static final Set<Block> SKIPPED = new HashSet<>(Arrays.asList(
            Blocks.REDSTONE_WIRE,
            Blocks.PUMPKIN_STEM,
            Blocks.MELON_STEM
    ));

    /** Untinted blocks: grey multiplier while burning, white (-1) otherwise. */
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

    /**
     * Vanilla-tinted blocks: keep the vanilla biome tint (so grass stays green)
     * and multiply every channel by the burn shade.
     */
    private static final IBlockColor TINTED_BURN_COLOR = new IBlockColor() {
        @Override
        public int colorMultiplier(net.minecraft.block.state.IBlockState state,
                                   net.minecraft.world.IBlockAccess world,
                                   net.minecraft.util.math.BlockPos pos, int tintIndex) {
            int vanilla = vanillaTint(state.getBlock(), world, pos, tintIndex);
            if (world == null || pos == null || vanilla < 0) {
                return vanilla;
            }
            float darkening = TTANTBRuntime.darkeningAt(pos);
            if (darkening <= 0f) {
                return vanilla;
            }
            float shade = DarknessRules.shade(darkening);
            int red = (int) (((vanilla >> 16) & 255) * shade);
            int green = (int) (((vanilla >> 8) & 255) * shade);
            int blue = (int) ((vanilla & 255) * shade);
            return (red << 16) | (green << 8) | blue;
        }
    };

    /** Reproduces the 1.12.2 vanilla tint for the blocks we take over. */
    private static int vanillaTint(Block block,
                                   net.minecraft.world.IBlockAccess world,
                                   net.minecraft.util.math.BlockPos pos, int tintIndex) {
        if (world == null || pos == null) {
            // Grass is tinted even without a world (item rendering): keep it green.
            return block == Blocks.GRASS ? 0x91BD59 : -1;
        }
        if (GRASS_TINTED.contains(block)) {
            return net.minecraft.world.biome.BiomeColorHelper.getGrassColorAtPos(world, pos);
        }
        if (FOLIAGE_TINTED.contains(block)) {
            return tintIndex == 0 ? net.minecraft.world.biome.BiomeColorHelper.getFoliageColorAtPos(world, pos) : -1;
        }
        if (WATER_TINTED.contains(block)) {
            return net.minecraft.world.biome.BiomeColorHelper.getWaterColorAtPos(world, pos);
        }
        return -1;
    }

    @SubscribeEvent
    public void onBlockColors(ColorHandlerEvent.Block event) {
        for (Block block : Block.REGISTRY) {
            if (SKIPPED.contains(block)) {
                continue;
            }
            if (GRASS_TINTED.contains(block) || FOLIAGE_TINTED.contains(block) || WATER_TINTED.contains(block)) {
                event.getBlockColors().registerBlockColorHandler(TINTED_BURN_COLOR, block);
            } else {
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
