package blueduck.compound_v.effect;

import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;

/** Toggle to charge projectiles you fire: they hit harder at higher levels (see ForgeEvents). */
public class AtomChargingEffect extends CompoundVEffect {
    public AtomChargingEffect() {
        super("atom_charging");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity)) {
            return;
        }
        if (entity.isPotionActive(ModPotions.CHARGING) || !(entity instanceof EntityPlayer)) {
            entity.addPotionEffect(new PotionEffect(ModPotions.CHARGING, 200, amplifier, false, false));
        }
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        if (player.isPotionActive(ModPotions.CHARGING)) {
            player.removePotionEffect(ModPotions.CHARGING);
        } else {
            player.addPotionEffect(new PotionEffect(ModPotions.CHARGING, 200, amplifier, false, false));
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        entity.removePotionEffect(ModPotions.CHARGING);
    }
}
