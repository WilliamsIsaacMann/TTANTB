package itamio.ttantb;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Version glue between the renderer and the shared smoke rules (1.12.2). */
public final class TTANTBRuntime {
    private static final SmokeLevelStorage STORAGE = new SmokeLevelStorage();
    private static List<BlockPos> firesInRange = new ArrayList<>();
    private static long firesScannedAt = 0L;
    private static long lastPruneAt = 0L;
    private static long lastMeshRefreshAt = 0L;

    private TTANTBRuntime() {
    }

    /** Darkening fraction [0, 1] for the block at pos; 0 when unaffected. */
    public static float darkeningAt(BlockPos pos) {
        if (!TTANTBConfig.enabled()) {
            return 0f;
        }
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return 0f;
        }
        long now = System.currentTimeMillis();
        prune(now);
        if (firesInRange.isEmpty() && now - firesScannedAt > 500L) {
            refreshFires(world);
        }
        final BlockPos target = pos.toImmutable();
        final double radius = TTANTBConfig.fireRadius();
        float smoke = STORAGE.smokeAt(target.toLong(), new SmokeLevelStorage.FireProbe() {
            @Override
            public float fireIntensity() {
                return nearbyFireIntensity(target, radius);
            }
        }, now);
        return DarknessRules.darkening(smoke, TTANTBConfig.maxDarkening());
    }

    private static float nearbyFireIntensity(BlockPos pos, double radius) {
        float best = 0f;
        for (BlockPos fire : firesInRange) {
            double dx = fire.getX() - pos.getX();
            double dy = fire.getY() - pos.getY();
            double dz = fire.getZ() - pos.getZ();
            best = Math.max(best, DarknessRules.fireIntensity(Math.sqrt(dx * dx + dy * dy + dz * dz), radius));
        }
        return best;
    }

    /** Rescans fires around the player at most twice a second. */
    private static void refreshFires(World world) {
        firesScannedAt = System.currentTimeMillis();
        if (Minecraft.getMinecraft().player == null) {
            return;
        }
        BlockPos origin = Minecraft.getMinecraft().player.getPosition();
        int r = (int) Math.ceil(TTANTBConfig.fireRadius()) + 16;
        List<BlockPos> fires = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.setPos(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!world.isBlockLoaded(cursor)) {
                        continue;
                    }
                    IBlockState state = world.getBlockState(cursor);
                    if (state.getMaterial() == Material.FIRE || state.getBlock() == Blocks.FIRE) {
                        fires.add(cursor.toImmutable());
                    }
                }
            }
        }
        firesInRange = fires;
    }

    /**
     * Chunk meshes bake the colour into the vertex buffer, so the darkening
     * only progresses when the affected chunks re-mesh. Once a second we ask
     * the client to rebuild the area around every nearby fire.
     */
    public static void tick() {
        if (!TTANTBConfig.enabled()) {
            return;
        }
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastMeshRefreshAt < 1000L) {
            return;
        }
        lastMeshRefreshAt = now;
        refreshFires(world);
        int r = (int) Math.ceil(TTANTBConfig.fireRadius()) + 1;
        for (BlockPos fire : firesInRange) {
            world.markBlockRangeForRenderUpdate(
                    fire.add(-r, -r, -r),
                    fire.add(r, r, r));
        }
    }

    private static void prune(long now) {
        if (now - lastPruneAt > 5_000L) {
            lastPruneAt = now;
            STORAGE.prune(now, TTANTBConfig.maxTrackedBlocks());
        }
    }
}
