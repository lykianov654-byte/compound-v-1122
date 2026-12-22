package blueduck.compound_v.util;

import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.MimicEffect;
import blueduck.compound_v.effect.PetrifyingGazeEffect;
import blueduck.compound_v.network.PowerKeyMessage;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import java.util.ArrayList;

/** Server side of the power keys: forwards push / hold / release / scroll to the right powers of the player. */
public class PowerDispatcher {
    public static void dispatch(EntityPlayerMP player, byte action, int data, int target, int[] excluded) {
        if (!player.isEntityAlive()) {
            return; // a dead player's body stays in the world until respawn: it must not use powers
        }
        boolean release = action == PowerKeyMessage.RELEASE;
        if (!release && PetrifyingGazeEffect.isPetrified(player)) {
            return;
        }
        // while a power is borrowed with Mimic, the key uses the borrowed power instead of copying again
        boolean borrowing = player.isPotionActive(ModPotions.MIMIC) && MimicEffect.getCopiedEffect(player) != null;
        for (PotionEffect inst : new ArrayList<PotionEffect>(player.getActivePotionEffects())) {
            if (!(inst.getPotion() instanceof CompoundVEffect)) {
                continue;
            }
            CompoundVEffect power = (CompoundVEffect) inst.getPotion();
            int id = Potion.getIdFromPotion(power);
            if (target >= 0) {
                if (id != target) {
                    continue;
                }
            } else if (contains(excluded, id)) {
                continue; // this power has a key of its own
            }
            int amplifier = inst.getAmplifier();
            if (release) {
                power.onRelease(player, amplifier);
                continue;
            }
            if (CompoundVEffect.arePowersSuppressed(player, power)) {
                continue;
            }
            if (borrowing && power instanceof MimicEffect
                    && (action == PowerKeyMessage.PUSH || action == PowerKeyMessage.HELD)) {
                continue;
            }
            if (action == PowerKeyMessage.PUSH) {
                power.activate(player, amplifier);
            } else if (action == PowerKeyMessage.HELD) {
                power.holdActivate(player, amplifier);
            } else if (action == PowerKeyMessage.SCROLL && power.usesScroll(player)) {
                power.scrollAdjust(player, amplifier, data);
            }
        }
    }

    private static boolean contains(int[] array, int value) {
        if (array != null) {
            for (int v : array) {
                if (v == value) {
                    return true;
                }
            }
        }
        return false;
    }
}
