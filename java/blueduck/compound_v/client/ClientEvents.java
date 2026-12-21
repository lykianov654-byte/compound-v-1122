package blueduck.compound_v.client;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.effect.SpeedsterEffect;
import blueduck.compound_v.network.NetworkHandler;
import blueduck.compound_v.network.PowerKeyMessage;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentString;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.CompoundVEffect;
import net.minecraftforge.client.event.MouseEvent;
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
        while (KeyBindings.HUD_KEY.isPressed()) {
            Config.setHudVisible(!Config.hudVisible);
            player.sendStatusMessage(new TextComponentString(Config.hudVisible ? "\u00a7aPower panel: ON" : "\u00a77Power panel: OFF"), true);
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

    /** Mouse wheel while the power key is held goes to the power (e.g. Telekinesis distance), not the hotbar. */
    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        int wheel = event.getDwheel();
        if (wheel == 0) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.currentScreen != null || !KeyBindings.POWER_KEY.isKeyDown()) {
            return;
        }
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                CompoundVEffect power = (CompoundVEffect) inst.getPotion();
                if (power.usesScrollWheel() && !CompoundVEffect.arePowersSuppressed(player, power)) {
                    NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.SCROLL, wheel > 0 ? 1 : -1));
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }
}
