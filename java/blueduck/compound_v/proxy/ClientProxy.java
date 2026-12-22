package blueduck.compound_v.proxy;

import blueduck.compound_v.client.KeyBindings;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        ClientRegistry.registerKeyBinding(KeyBindings.POWER_KEY);
        ClientRegistry.registerKeyBinding(KeyBindings.HUD_KEY);
        for (net.minecraft.client.settings.KeyBinding kb : KeyBindings.POWER_KEYS.values()) {
            ClientRegistry.registerKeyBinding(kb);
        }
    }
}
