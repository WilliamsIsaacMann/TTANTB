package itamio.betterleafdrops;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/** NeoForge entry point. Silent: never sends chat messages. */
@Mod(BetterLeafDropsMod.MODID)
public class BetterLeafDropsMod {
    public static final String MODID = "betterleafdrops";

    public BetterLeafDropsMod(IEventBus modEventBus) {
        LeafDropsConfig.load(FMLPaths.CONFIGDIR.get().resolve("betterleafdrops.json"));
        LeafDropsModifier.SERIALIZERS.register(modEventBus);
        System.out.println("[Better Leaf Drops] loaded");
    }
}
