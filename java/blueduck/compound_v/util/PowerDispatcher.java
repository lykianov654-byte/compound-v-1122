package blueduck.compound_v.util;

import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.network.PowerKeyMessage;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;

import java.util.ArrayList;

/** Server side of the power key: forwards push / hold / release / scroll to every power the player has. */
public class PowerDispatcher {
    public static void dispatch(EntityPlayerMP player, byte action, int data) {
        if (action == PowerKeyMessage.RELEASE) {
            for (PotionEffect inst : new ArrayList<PotionEffect>(player.getActivePotionEffects())) {
                if (inst.getPotion() instanceof CompoundVEffect) {
                    ((CompoundVEffect) inst.getPotion()).onRelease(player, inst.getAmplifier());
                }
            }
            return;
        }
        if (CompoundVEffect.arePowersSuppressed(player)) {
            return;
        }
        for (PotionEffect inst : new ArrayList<PotionEffect>(player.getActivePotionEffects())) {
            if (!(inst.getPotion() instanceof CompoundVEffect)) {
                continue;
            }
            CompoundVEffect power = (CompoundVEffect) inst.getPotion();
            int amplifier = inst.getAmplifier();
            if (action == PowerKeyMessage.PUSH) {
                power.activate(player, amplifier);
            } else if (action == PowerKeyMessage.HELD) {
                power.holdActivate(player, amplifier);
            } else if (action == PowerKeyMessage.SCROLL && power.usesScroll(player)) {
                power.scrollAdjust(player, amplifier, data);
            }
        }
    }
}
