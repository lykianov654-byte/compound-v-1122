package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

public class LevitationEffect extends CompoundVEffect {
    public LevitationEffect() {
        super("levitation");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (!arePowersSuppressed(entity) && entity instanceof EntityPlayerMP
                && entity.isPotionActive(MobEffects.LEVITATION)) {
            entity.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 200, 4, false, false));
        }
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        if (player.isPotionActive(MobEffects.LEVITATION)) {
            player.removePotionEffect(MobEffects.LEVITATION);
        } else {
            player.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 200, 4, false, false));
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        entity.removePotionEffect(MobEffects.LEVITATION);
    }
}
