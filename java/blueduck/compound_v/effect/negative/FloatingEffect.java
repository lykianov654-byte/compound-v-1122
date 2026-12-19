package blueduck.compound_v.effect.negative;

import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

public class FloatingEffect extends BadCompoundVEffect {
    public FloatingEffect() {
        super("floating");
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        entity.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 200, 2, false, false));
        // 1.12.2 worlds are only 256 blocks tall, so the original 750 / 1000 limits are scaled down
        if (entity.getPosition().getY() > 300) {
            entity.attackEntityFrom(DamageSource.GENERIC, 2.0F);
        }
        if (entity.getPosition().getY() > 600) {
            entity.removePotionEffect(ModPotions.FLOATING);
        }
    }
}
