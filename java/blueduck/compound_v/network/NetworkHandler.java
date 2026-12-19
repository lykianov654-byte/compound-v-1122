package blueduck.compound_v.network;

import blueduck.compound_v.CompoundVMod;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public class NetworkHandler {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(CompoundVMod.MODID);

    public static void init() {
        CHANNEL.registerMessage(PowerKeyMessage.Handler.class, PowerKeyMessage.class, 0, Side.SERVER);
    }

    public static void sendToServer(PowerKeyMessage msg) {
        CHANNEL.sendToServer(msg);
    }
}
