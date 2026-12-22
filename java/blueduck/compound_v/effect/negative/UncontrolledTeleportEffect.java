package blueduck.compound_v.effect.negative;

import blueduck.compound_v.Config;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** Failure: you randomly blink away, like eating a chorus fruit. */
public class UncontrolledTeleportEffect extends BadCompoundVEffect {
    public UncontrolledTeleportEffect() {
        super("uncontrolled_teleport");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int interval = Math.max(1, Config.uncontrolledTeleportInterval);
        return duration % interval == 0;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (entity.getRNG().nextDouble() >= Config.uncontrolledTeleportChance) {
            return;
        }
        double ox = entity.posX;
        double oy = entity.posY;
        double oz = entity.posZ;
        for (int i = 0; i < 16; i++) {
            double x = entity.posX + (entity.getRNG().nextDouble() - 0.5D) * 32.0D;
            double y = MathHelper.clamp(entity.posY + (double) (entity.getRNG().nextInt(16) - 8), 0.0D, (double) (entity.world.getActualHeight() - 1));
            double z = entity.posZ + (entity.getRNG().nextDouble() - 0.5D) * 32.0D;
            if (entity.isRiding()) {
                entity.dismountRidingEntity();
            }
            if (entity.attemptTeleport(x, y, z)) {
                entity.world.playSound(null, ox, oy, oz, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.NEUTRAL, 1.0F, 1.0F);
                entity.playSound(SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, 1.0F, 1.0F);
                break;
            }
        }
    }
}
