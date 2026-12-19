package blueduck.compound_v.effect.negative;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

public class BlindnessEffect extends BadCompoundVEffect {
    public BlindnessEffect() {
        super("blindness");
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        entity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 200, 0, false, false));
    }
}
