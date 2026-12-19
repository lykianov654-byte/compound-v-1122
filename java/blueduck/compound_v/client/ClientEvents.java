package blueduck.compound_v.client;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.effect.SpeedsterEffect;
import blueduck.compound_v.network.NetworkHandler;
import blueduck.compound_v.network.PowerKeyMessage;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.MobEffects;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Reads the power key and reports its state to the server. */
@Mod.EventBusSubscriber(modid = CompoundVMod.MODID, value = Side.CLIENT)
public class ClientEvents {
    private static boolean powerKeyWasDown = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null) {
            powerKeyWasDown = false;
            return;
        }

        // Speedster step height has to be set on the client as well, or the movement is rubber-banded.
        boolean fast = player.isPotionActive(ModPotions.SPEEDSTER) && player.isPotionActive(MobEffects.SPEED);
        if (fast) {
            player.stepHeight = SpeedsterEffect.STEP_HEIGHT;
        } else if (player.stepHeight == SpeedsterEffect.STEP_HEIGHT) {
            player.stepHeight = SpeedsterEffect.DEFAULT_STEP_HEIGHT;
        }

        if (mc.currentScreen != null) {
            return;
        }
        if (player.isSpectator()) {
            KeyBindings.POWER_KEY.isPressed(); // swallow the press
            powerKeyWasDown = false;
            return;
        }

        boolean heldNow = KeyBindings.POWER_KEY.isKeyDown();
        boolean clicked = KeyBindings.POWER_KEY.isPressed();
        if (clicked && heldNow) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.PUSH));
        }
        if (heldNow) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.HELD));
        } else if (powerKeyWasDown) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.RELEASE));
        }
        powerKeyWasDown = heldNow;
    }
}
