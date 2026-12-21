package blueduck.compound_v.effect.negative;

import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;

/** Failure: you glow with radiation and irradiate everything around you (and yourself). */
public class RadioactiveDecayEffect extends BadCompoundVEffect {
    private static final double OUTER_RANGE = 12.0D;
    private static final double MID_RANGE = 8.0D;
    private static final double INNER_RANGE = 4.0D;
    private static final int IRRADIATE_DURATION = 300;

    public RadioactiveDecayEffect() {
        super("radioactive_decay");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (!(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        player.addPotionEffect(new PotionEffect(ModPotions.IRRADIATED, IRRADIATE_DURATION, 0, false, false));
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, OUTER_RANGE)) {
            double dist = target.getDistance(player);
            int level = dist <= INNER_RANGE ? 2 : dist <= MID_RANGE ? 1 : 0;
            target.addPotionEffect(new PotionEffect(ModPotions.IRRADIATED, IRRADIATE_DURATION, level, false, true));
        }
    }
}
