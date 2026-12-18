package itamio.ttantb;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = TTANTBMod.MODID, name = "Things That Are Near Fire Turn Black", version = "1.0.0",
        acceptableRemoteVersions = "*")
public class TTANTBMod {
    public static final String MODID = "ttantb";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        TTANTBConfig.load(event.getSuggestedConfigurationFile().toPath());
        if (event.getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new TTANTBHandler());
        }
    }
}
