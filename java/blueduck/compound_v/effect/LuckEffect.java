package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.PotionEffect;
import blueduck.compound_v.registry.ModPotions;

/**
 * Luck: +1 / +2 / +3 of the vanilla Luck attribute for levels 1..3. In 1.12.2 the potion system applies the
 * attribute modifier itself (amount * (amplifier + 1)), so no tick logic is needed.
 */
public class LuckEffect extends CompoundVEffect {
    public LuckEffect() {
        super("luck");
        this.registerPotionAttributeModifier(SharedMonsterAttributes.LUCK, "c3a7e1b9-4d5f-4e2a-8b1c-9f3d2e6a7c90", 1.0D, 0);
    }

    /** Luck does not boost melee damage. */
    @Override
    public double getStrengthMultiplier(int amplifier) {
        return 1.0D;
    }

    public static int getLuckLevel(EntityLivingBase entity) {
        PotionEffect instance = entity.getActivePotionEffect(ModPotions.LUCK);
        return instance == null ? 0 : instance.getAmplifier() + 1;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return false;
    }
}
