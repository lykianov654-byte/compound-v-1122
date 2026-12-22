package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

public class InvisibilityEffect extends CompoundVEffect {
    public InvisibilityEffect() {
        super("invisibility");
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
        // players toggle it on/off with the power key; mobs are always invisible
        if (entity.isPotionActive(MobEffects.INVISIBILITY) || !(entity instanceof EntityPlayer)) {
            entity.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 200, 0, false, false));
        }
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        if (player.isPotionActive(MobEffects.INVISIBILITY)) {
            player.removePotionEffect(MobEffects.INVISIBILITY);
        } else {
            player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 200, 0, false, false));
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        entity.removePotionEffect(MobEffects.INVISIBILITY);
    }
}
