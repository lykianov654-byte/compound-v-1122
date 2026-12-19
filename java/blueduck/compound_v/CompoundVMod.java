package blueduck.compound_v;

import blueduck.compound_v.network.NetworkHandler;
import blueduck.compound_v.proxy.CommonProxy;
import blueduck.compound_v.registry.ModPotions;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Compound V - port of the 1.20.1 Forge mod (by Blue Duck) to Forge 1.12.2.
 */
@Mod(modid = CompoundVMod.MODID, name = CompoundVMod.NAME, version = CompoundVMod.VERSION,
        acceptedMinecraftVersions = "[1.12.2]")
public class CompoundVMod {
    public static final String MODID = "compound_v";
    public static final String NAME = "Compound V";
    public static final String VERSION = "2.3.6-1.12.2-port1";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "blueduck.compound_v.proxy.ClientProxy",
            serverSide = "blueduck.compound_v.proxy.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Config.load(event.getSuggestedConfigurationFile());
        NetworkHandler.init();
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // Registry events have fired by now, so all potions exist.
        Config.rebuildTierMap();
        ModPotions.setupMatrices();
        proxy.init();
    }
}
