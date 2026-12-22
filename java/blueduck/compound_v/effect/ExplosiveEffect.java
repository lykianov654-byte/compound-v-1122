package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hold the key for 3 seconds to detonate yourself in a blast that hurts everything around you. */
public class ExplosiveEffect extends CompoundVEffect {
    private static final int CHARGE_DURATION = 60;
    private static final Map<UUID, Integer> chargeTimer = new ConcurrentHashMap<UUID, Integer>();
    private static final Map<UUID, Long> cooldownUntil = new ConcurrentHashMap<UUID, Long>();
    private static final Map<UUID, Long> lastHoldTick = new ConcurrentHashMap<UUID, Long>();

    public ExplosiveEffect() {
        super("explosive");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return super.getStrengthMultiplier(amplifier) * 1.25D;
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.8D;
    }

    public static boolean isCharging(UUID uuid) {
        return chargeTimer.containsKey(uuid);
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        long now = world.getTotalWorldTime();
        lastHoldTick.put(uuid, now);
        long cd = cooldownUntil.containsKey(uuid) ? cooldownUntil.get(uuid) : 0L;
        if (now < cd) {
            PowerUtil.message(player, "\u00a77Explosive cooldown: " + ((cd - now) / 20L) + "s");
            return;
        }
        if (!chargeTimer.containsKey(uuid)) {
            chargeTimer.put(uuid, 0);
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 1.0F, 1.0F);
        }
        int timer = chargeTimer.get(uuid) + 1;
        chargeTimer.put(uuid, timer);
        float chargePercent = (float) timer / CHARGE_DURATION;
        PowerUtil.message(player, "\u00a76\u00a7lExplosive charging: " + Math.max(0, (CHARGE_DURATION - timer) / 20) + "s");
        if (timer % 4 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + player.height * 0.5D, player.posZ,
                    (int) (2.0F + chargePercent * 10.0F), 0.3D, 0.3D, 0.3D, 0.05D);
        }
        if (chargePercent > 0.7D && timer % 3 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.FLAME, player.posX, player.posY + player.height * 0.5D, player.posZ,
                    1, 0.0D, 0.0D, 0.0D, 0.02D);
        }
        if (timer % 20 == 0) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 0.5F + chargePercent * 0.5F, 0.8F + chargePercent * 0.6F);
        }
        if (timer >= CHARGE_DURATION) {
            this.detonate(player, world);
            chargeTimer.remove(uuid);
            cooldownUntil.put(uuid, world.getTotalWorldTime() + Config.explosiveCooldown);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        UUID uuid = player.getUniqueID();
        if (chargeTimer.containsKey(uuid)) {
            long lastHold = lastHoldTick.containsKey(uuid) ? lastHoldTick.get(uuid) : 0L;
            if (player.getServerWorld().getTotalWorldTime() - lastHold >= 2L) {
                chargeTimer.remove(uuid);
                PowerUtil.message(player, "\u00a77Explosion cancelled");
            }
        }
    }

    private void detonate(EntityPlayerMP player, WorldServer world) {
        float radius = (float) Config.explosiveBlastRadius;
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, radius)) {
            double dist = target.getDistance(player);
            float falloff = 1.0F - (float) (dist / radius);
            float damage = radius * 3.0F * falloff;
            CompoundVEffect.powerHurt(target, DamageSource.causePlayerDamage(player), damage);
            PowerUtil.knockAway(player, target, 2.0D * falloff, 0.5D * falloff);
        }
        // the player is the exploder, so the explosion itself does not hurt them
        world.newExplosion(player, player.posX, player.posY + 0.5D, player.posZ, radius, false, Config.explosivePlayerBlockDamage);
        PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ, 40, 2.0D, 1.0D, 2.0D, 0.1D);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            UUID uuid = entity.getUniqueID();
            chargeTimer.remove(uuid);
            cooldownUntil.remove(uuid);
            lastHoldTick.remove(uuid);
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        chargeTimer.remove(entity.getUniqueID());
        lastHoldTick.remove(entity.getUniqueID());
    }
}
