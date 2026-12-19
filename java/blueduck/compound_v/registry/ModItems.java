package blueduck.compound_v.registry;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.item.AntiVItem;
import blueduck.compound_v.item.CompoundVItem;
import blueduck.compound_v.item.V1Item;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = CompoundVMod.MODID)
public class ModItems {
    public static final Item COMPOUND_V = new CompoundVItem("compound_v", true);
    public static final Item TEMP_V = new CompoundVItem("temp_v", false);
    public static final Item V1 = new V1Item("v1");
    public static final Item ANTI_V = new AntiVItem("anti_v");

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(COMPOUND_V, TEMP_V, V1, ANTI_V);
    }
}
