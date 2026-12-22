package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

import java.util.List;

public class NightVisionEffect extends CompoundVEffect {
    public NightVisionEffect() {
        super("night_vision");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (!arePowersSuppressed(entity)) {
            entity.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 400, 0, false, false));
        }
    }

    /** Heat-vision pulse: everything living within 32 blocks glows for 30 seconds. */
    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        List<EntityLivingBase> nearby = player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(48.0D));
        for (EntityLivingBase living : nearby) {
            if (living.isEntityAlive() && living.getDistanceSq(player) <= 32.0D * 32.0D) {
                living.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 600, 0, false, false));
            }
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        entity.removePotionEffect(MobEffects.NIGHT_VISION);
    }
}
