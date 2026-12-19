package blueduck.compound_v.effect.negative;

import blueduck.compound_v.Config;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

public class WitherEffect extends BadCompoundVEffect {
    public WitherEffect() {
        super("wither");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        entity.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, Math.max(0, Config.witherAmplifier), false, true));
    }
}
