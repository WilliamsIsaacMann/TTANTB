package itamio.betterleafdrops;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge 1.21.1 entry point. Silent: never sends chat messages. */
@Mod(BetterLeafDropsMod.MODID)
public class BetterLeafDropsMod {
    public static final String MODID = "betterleafdrops";

    public BetterLeafDropsMod() {
        LeafDropsConfig.load(FMLPaths.CONFIGDIR.get().resolve("betterleafdrops.json"));
        LeafDropsModifier.SERIALIZERS.register(FMLJavaModLoadingContext.get().getModEventBus());
        System.out.println("[Better Leaf Drops] loaded on 1.21.1-forge");
    }
}
