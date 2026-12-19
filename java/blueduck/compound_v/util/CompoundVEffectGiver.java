package blueduck.compound_v.util;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** One entry of an effect pool: a power plus how many levels it has. */
public class CompoundVEffectGiver {
    public final Potion potion;
    /** Highest amplifier of this power (levels - 1). */
    public final int levels;

    public CompoundVEffectGiver(Potion potion, int maxLevel) {
        this.potion = potion;
        this.levels = maxLevel - 1;
    }

    /** Applies the power at a random level below the maximum (the maximum itself needs V1 or level-ups). */
    public void apply(EntityLivingBase entity, boolean permanent) {
        int amplifier = this.levels == 0 ? 0 : entity.getRNG().nextInt(this.levels);
        entity.addPotionEffect(new PotionEffect(this.potion,
                permanent ? ModPotions.PERMANENT_DURATION : Config.tempVDuration, amplifier, false, false));
    }

    public void applyMaxLevel(EntityLivingBase entity) {
        entity.addPotionEffect(new PotionEffect(this.potion, ModPotions.PERMANENT_DURATION, this.levels, false, false));
    }
}
