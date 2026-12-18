package itamio.betterleafdrops;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = BetterLeafDropsMod.MODID, name = "Better Leaf Drops", version = "1.0.0",
        acceptableRemoteVersions = "*")
public class BetterLeafDropsMod {
    public static final String MODID = "betterleafdrops";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LeafDropsConfig.load(event.getSuggestedConfigurationFile().toPath());
        MinecraftForge.EVENT_BUS.register(new LeafDropsHandler());
    }
}
