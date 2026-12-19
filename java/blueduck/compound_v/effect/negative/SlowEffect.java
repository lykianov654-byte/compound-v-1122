package blueduck.compound_v.effect.negative;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

public class SlowEffect extends BadCompoundVEffect {
    public SlowEffect() {
        super("slowness");
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        entity.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 200, amplifier, false, false));
        entity.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 200, amplifier, false, false));
        entity.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 200, 0, false, false));
    }
}
