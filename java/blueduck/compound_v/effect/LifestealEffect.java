package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;

/** The actual healing is done in ForgeEvents (LivingDamageEvent / LivingHealEvent). */
public class LifestealEffect extends CompoundVEffect {
    public LifestealEffect() {
        super("lifesteal");
    }

    public static double getHealFraction(int amplifier) {
        double[] fracs = Config.lifestealLevelFractions;
        if (fracs == null || fracs.length == 0) {
            return 0.2D;
        }
        int idx = Math.max(0, Math.min(amplifier, fracs.length - 1));
        return fracs[idx];
    }

    public static boolean suppressesNaturalRegen(EntityLivingBase entity) {
        return entity.isPotionActive(ModPotions.LIFESTEAL) && !arePowersSuppressed(entity);
    }
}
