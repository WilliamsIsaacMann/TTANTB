package itamio.ttantb;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Version glue between the renderer and the shared smoke rules. */
public final class TTANTBRuntime {
    private static final SmokeLevelStorage STORAGE = new SmokeLevelStorage();
    private static List<BlockPos> firesInRange = new ArrayList<>();
    private static long firesScannedAt = 0L;
    private static long lastPruneAt = 0L;

    private TTANTBRuntime() {
    }

    /** Darkening fraction [0, 1] for the block at pos; 0 when unaffected. */
    public static float darkeningAt(BlockPos pos) {
        if (!TTANTBConfig.enabled()) {
            return 0f;
        }
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return 0f;
        }
        long now = System.currentTimeMillis();
        prune(now);
        if (firesInRange.isEmpty() && now - firesScannedAt > 500L) {
            refreshFires(level);
        }
        final BlockPos target = pos.immutable();
        final double radius = TTANTBConfig.fireRadius();
        float smoke = STORAGE.smokeAt(target.asLong(), () -> nearbyFireIntensity(target, radius), now);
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
    private static void refreshFires(Level level) {
        firesScannedAt = System.currentTimeMillis();
        if (Minecraft.getInstance().player == null) {
            return;
        }
        BlockPos origin = Minecraft.getInstance().player.blockPosition();
        int r = (int) Math.ceil(TTANTBConfig.fireRadius()) + 16;
        List<BlockPos> fires = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (state.is(BlockTags.FIRE) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
                        fires.add(cursor.immutable());
                    }
                }
            }
        }
        firesInRange = fires;
    }

    private static void prune(long now) {
        if (now - lastPruneAt > 5_000L) {
            lastPruneAt = now;
            STORAGE.prune(now, TTANTBConfig.maxTrackedBlocks());
        }
    }
}
