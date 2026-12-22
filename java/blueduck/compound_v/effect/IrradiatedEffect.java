package blueduck.compound_v.effect;

import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

/**
 * Native replacement for the "Irradiated" effect of Alex's Caves (which does not exist on 1.12.2).
 * Damage over time; level 0 and 1 cannot kill, level 2 and above can.
 */
public class IrradiatedEffect extends IconPotion {
    public IrradiatedEffect() {
        super("irradiated", true, 0x9ACD32);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int interval = Math.max(8, 50 >> Math.min(amplifier, 3));
        return duration % interval == 0;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.world.isRemote) {
            return;
        }
        if (entity.isPotionActive(ModPotions.RADIOACTIVE)) {
            return; // radioactive people are immune to radiation
        }
        if (amplifier >= 2 || entity.getHealth() > 2.0F) {
            entity.attackEntityFrom(DamageSource.MAGIC, 1.0F);
        }
    }
}
