package itamio.betterleafdrops;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric entry point. Silent: never sends chat messages. */
public class BetterLeafDropsMod implements ModInitializer {
    @Override
    public void onInitialize() {
        LeafDropsConfig.load(FabricLoader.getInstance().getConfigDir().resolve("betterleafdrops.json"));
        System.out.println("[Better Leaf Drops] loaded");
    }
}
