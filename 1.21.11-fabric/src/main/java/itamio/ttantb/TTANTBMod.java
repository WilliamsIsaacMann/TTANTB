package itamio.ttantb;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class TTANTBMod implements ClientModInitializer {
    public static final String MODID = "ttantb";

    @Override
    public void onInitializeClient() {
        TTANTBConfig.load(FabricLoader.getInstance().getConfigDir().resolve("ttantb.json"));
    }
}
