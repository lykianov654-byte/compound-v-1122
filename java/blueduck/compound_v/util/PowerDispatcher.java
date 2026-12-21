package blueduck.compound_v.util;

import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.MimicEffect;
import blueduck.compound_v.effect.PetrifyingGazeEffect;
import blueduck.compound_v.network.PowerKeyMessage;
import blueduck.compound_v.registry.ModPotions;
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
        if (PetrifyingGazeEffect.isPetrified(player)) {
            return;
        }
        // while a power is borrowed with Mimic, the key uses the borrowed power instead of copying again
        boolean borrowing = player.isPotionActive(ModPotions.MIMIC) && MimicEffect.getCopiedEffect(player) != null;
        for (PotionEffect inst : new ArrayList<PotionEffect>(player.getActivePotionEffects())) {
            if (!(inst.getPotion() instanceof CompoundVEffect)) {
                continue;
            }
            CompoundVEffect power = (CompoundVEffect) inst.getPotion();
            if (CompoundVEffect.arePowersSuppressed(player, power)) {
                continue;
            }
            if (borrowing && power instanceof MimicEffect
                    && (action == PowerKeyMessage.PUSH || action == PowerKeyMessage.HELD)) {
                continue;
            }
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
