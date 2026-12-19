package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.WorldServer;

/** The more health the holder is missing, the harder melee hits land (applied in ForgeEvents). */
public class BerserkerEffect extends CompoundVEffect {
    public BerserkerEffect() {
        super("berserker");
    }

    public static float getDamageMultiplier(EntityLivingBase entity) {
        float healthPercent = entity.getHealth() / entity.getMaxHealth();
        float missingPercent = 1.0F - healthPercent;
        return 1.0F + 3.0F * (float) Math.pow(missingPercent, 1.5D);
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        float missing = 1.0F - player.getHealth() / player.getMaxHealth();
        if (missing < 0.1F) {
            return;
        }
        if (player.ticksExisted % 5 == 0) {
            world.spawnParticle(EnumParticleTypes.VILLAGER_ANGRY, player.posX, player.posY + 1.0D, player.posZ,
                    1 + (int) (missing * 4.0F), 0.2D + missing * 0.3D, 0.5D, 0.2D + missing * 0.3D, 0.01D);
        }
        if (missing > 0.5F && player.ticksExisted % 8 == 0) {
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 0.5D, player.posZ,
                    2 + (int) (missing * 4.0F), 0.4D, 0.6D, 0.4D, 0.02D);
        }
        if (missing > 0.75F && player.ticksExisted % 4 == 0) {
            world.spawnParticle(EnumParticleTypes.FLAME, player.posX, player.posY + 1.2D, player.posZ,
                    3, 0.15D, 0.3D, 0.15D, 0.03D);
        }
        if (missing > 0.7F) {
            int beatInterval = missing > 0.9F ? 15 : 25;
            if (player.ticksExisted % beatInterval == 0) {
                world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.BLOCK_NOTE_BASEDRUM,
                        SoundCategory.PLAYERS, 0.3F + missing * 0.4F, 0.5F + missing * 0.3F);
            }
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }
}
