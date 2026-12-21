package blueduck.compound_v.effect.negative;

import blueduck.compound_v.effect.HeadPopEffect;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Failure: after 10 seconds your own head pops. */
public class UncontrolledHeadPopEffect extends BadCompoundVEffect {
    private static final int FUSE_TICKS = 200;
    private static final Map<UUID, Integer> countdown = new ConcurrentHashMap<UUID, Integer>();

    public UncontrolledHeadPopEffect() {
        super("uncontrolled_head_pop");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        UUID uuid = entity.getUniqueID();
        int t = countdown.containsKey(uuid) ? countdown.get(uuid) : FUSE_TICKS;
        double hx = entity.posX;
        double hy = entity.posY + entity.height;
        double hz = entity.posZ;
        float progress = 1.0F - (float) t / FUSE_TICKS;
        if (t % Math.max(2, (int) (12.0F * (1.0F - progress))) == 0) {
            PowerUtil.particles(entity.world, EnumParticleTypes.DAMAGE_INDICATOR, hx, hy, hz, 1 + (int) (progress * 6.0F), 0.2D, 0.2D, 0.2D, 0.0D);
            PowerUtil.sound(entity.world, hx, entity.posY, hz, SoundEvents.BLOCK_NOTE_BASEDRUM, 0.6F, 0.5F + progress);
        }
        t--;
        if (t <= 0) {
            countdown.remove(uuid);
            entity.hurtResistantTime = 0;
            entity.attackEntityFrom(DamageSource.MAGIC, 1000.0F);
            HeadPopEffect.spawnHeadPopBurst(entity.world, hx, hy, hz, entity.posY, true, entity.getRNG());
        } else {
            countdown.put(uuid, t);
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            countdown.remove(entity.getUniqueID());
        }
    }
}
