package blueduck.compound_v.effect.negative;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Failure: a 3 second fuse starts as soon as you get it, then you blow up. */
public class UncontrolledExplosionEffect extends BadCompoundVEffect {
    private static final int FUSE_TICKS = 60;
    private static final Map<UUID, Integer> fuse = new ConcurrentHashMap<UUID, Integer>();

    public UncontrolledExplosionEffect() {
        super("uncontrolled_explosion");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        UUID uuid = entity.getUniqueID();
        int t = fuse.containsKey(uuid) ? fuse.get(uuid) : FUSE_TICKS;
        float progress = 1.0F - (float) t / FUSE_TICKS;
        int rate = Math.max(1, (int) (8.0F * (1.0F - progress)));
        if (t % rate == 0) {
            PowerUtil.particles(entity.world, EnumParticleTypes.SMOKE_NORMAL, entity.posX, entity.posY + entity.height * 0.7D, entity.posZ,
                    2, 0.2D, 0.3D, 0.2D, 0.01D);
            PowerUtil.particles(entity.world, EnumParticleTypes.CLOUD, entity.posX, entity.posY + entity.height, entity.posZ,
                    1 + (int) (progress * 4.0F), 0.2D, 0.3D, 0.2D, 0.02D);
            PowerUtil.sound(entity.world, entity, SoundEvents.ENTITY_CREEPER_PRIMED, 0.4F, 0.8F + progress);
        }
        t--;
        if (t <= 0) {
            fuse.remove(uuid);
            this.detonate(entity);
        } else {
            fuse.put(uuid, t);
        }
    }

    private void detonate(EntityLivingBase entity) {
        double x = entity.posX;
        double y = entity.posY + entity.height * 0.5D;
        double z = entity.posZ;
        float power = (float) Config.uncontrolledExplosionPower;
        entity.hurtResistantTime = 0;
        entity.attackEntityFrom(new DamageSource("explosion").setExplosion(), 1000.0F);
        entity.world.newExplosion(null, x, y, z, power, false, Config.uncontrolledExplosionBreaksBlocks);
        PowerUtil.particles(entity.world, EnumParticleTypes.FLAME, x, entity.posY + 1.0D, z, 40, 2.0D, 1.0D, 2.0D, 0.1D);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            fuse.remove(entity.getUniqueID());
        }
    }
}
