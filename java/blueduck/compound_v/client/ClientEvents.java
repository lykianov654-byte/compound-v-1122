package blueduck.compound_v.client;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.SpeedsterEffect;
import blueduck.compound_v.network.NetworkHandler;
import blueduck.compound_v.network.PowerKeyMessage;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the power keys and reports their state to the server. */
@Mod.EventBusSubscriber(modid = CompoundVMod.MODID, value = Side.CLIENT)
public class ClientEvents {
    private static final String GLOBAL = "_global";
    private static final Map<String, Boolean> wasDown = new HashMap<String, Boolean>();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null) {
            wasDown.clear();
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
            PowerUtil.msg(player, Config.hudVisible ? "msg.compound_v.hud_on" : "msg.compound_v.hud_off");
        }
        if (player.isSpectator() || player.getHealth() <= 0.0F) {
            KeyBindings.POWER_KEY.isPressed(); // swallow the press
            wasDown.clear();
            return;
        }

        // powers that have a key of their own
        List<Integer> excludedList = new ArrayList<Integer>();
        List<String> handled = new ArrayList<String>();
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                CompoundVEffect power = (CompoundVEffect) inst.getPotion();
                if (KeyBindings.hasOwnKey(power.effectName)) {
                    int id = Potion.getIdFromPotion(power);
                    excludedList.add(id);
                    handled.add(power.effectName);
                    handleKey(KeyBindings.POWER_KEYS.get(power.effectName), power.effectName, id, null);
                }
            }
        }
        // drop stale presses of keys whose power is not active
        for (Map.Entry<String, KeyBinding> e : KeyBindings.POWER_KEYS.entrySet()) {
            if (!handled.contains(e.getKey())) {
                while (e.getValue().isPressed()) {
                    // swallow
                }
                if (Boolean.TRUE.equals(wasDown.get(e.getKey()))) {
                    wasDown.put(e.getKey(), false);
                }
            }
        }
        int[] excluded = new int[excludedList.size()];
        for (int i = 0; i < excluded.length; i++) {
            excluded[i] = excludedList.get(i);
        }
        // the common key drives every other power
        handleKey(KeyBindings.POWER_KEY, GLOBAL, -1, excluded);
    }

    private static void handleKey(KeyBinding key, String stateKey, int target, int[] excluded) {
        boolean heldNow = key.isKeyDown();
        boolean clicked = key.isPressed();
        if (clicked && heldNow) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.PUSH, 0, target, excluded));
        }
        boolean was = Boolean.TRUE.equals(wasDown.get(stateKey));
        if (heldNow) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.HELD, 0, target, excluded));
        } else if (was) {
            NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.RELEASE, 0, target, excluded));
        }
        wasDown.put(stateKey, heldNow);
    }

    /** Mouse wheel while a power's key is held goes to the power (e.g. Telekinesis distance), not the hotbar. */
    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        int wheel = event.getDwheel();
        if (wheel == 0) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.currentScreen != null) {
            return;
        }
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                CompoundVEffect power = (CompoundVEffect) inst.getPotion();
                if (power.usesScrollWheel() && !CompoundVEffect.arePowersSuppressed(player, power)
                        && KeyBindings.keyFor(power.effectName).isKeyDown()) {
                    NetworkHandler.sendToServer(new PowerKeyMessage(PowerKeyMessage.SCROLL, wheel > 0 ? 1 : -1,
                            Potion.getIdFromPotion(power), null));
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }
}
