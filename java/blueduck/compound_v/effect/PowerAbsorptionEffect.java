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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Soaks up damage (and falls) into a charge, then releases it by holding the key (focused on a target, or as a burst). */
public class PowerAbsorptionEffect extends CompoundVEffect {
    public static final float MAX_CHARGE = 100.0F;
    private static final Map<UUID, Float> chargeMap = new ConcurrentHashMap<UUID, Float>();
    private static final Map<UUID, Long> lastDischargeTick = new ConcurrentHashMap<UUID, Long>();

    public PowerAbsorptionEffect() {
        super("power_absorption");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    public static void addCharge(UUID playerUUID, float damageAmount) {
        float current = chargeMap.containsKey(playerUUID) ? chargeMap.get(playerUUID) : 0.0F;
        chargeMap.put(playerUUID, Math.min(MAX_CHARGE, current + damageAmount * 3.0F));
    }

    public static float getChargePercent(UUID playerUUID) {
        return (chargeMap.containsKey(playerUUID) ? chargeMap.get(playerUUID) : 0.0F) / MAX_CHARGE;
    }

    public static void clearCharge(UUID playerUUID) {
        chargeMap.remove(playerUUID);
        lastDischargeTick.remove(playerUUID);
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        float percent = getChargePercent(player.getUniqueID());
        if (percent > 0.05F) {
            PowerUtil.particles(player.getServerWorld(), EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + 1.0D, player.posZ,
                    (int) (1.0F + percent * 5.0F), 0.3D, 0.5D, 0.3D, 0.02D);
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        int display = (int) (getChargePercent(player.getUniqueID()) * 100.0F);
        PowerUtil.message(player, "\u00a76Charge: \u00a7e" + display + "%");
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        float charge = chargeMap.containsKey(uuid) ? chargeMap.get(uuid) : 0.0F;
        float percent = charge / MAX_CHARGE;
        if (percent < 0.1F) {
            PowerUtil.message(player, "\u00a77Charge too low...");
            return;
        }
        long now = world.getTotalWorldTime();
        long lastTick = lastDischargeTick.containsKey(uuid) ? lastDischargeTick.get(uuid) : 0L;
        if (now - lastTick < Config.powerplexDischargeTickRate) {
            return;
        }
        lastDischargeTick.put(uuid, now);
        chargeMap.put(uuid, Math.max(0.0F, charge - 1.0F));
        int display = (int) (getChargePercent(uuid) * 100.0F);
        DamageSource source = DamageSource.causePlayerDamage(player);
        EntityLivingBase focus = PowerUtil.getLookTarget(player, Config.powerplexFocusRange);
        if (focus == null) {
            double radius = Config.powerplexDischargeRadius;
            float damage = (float) Config.powerplexDischargeDamage * percent;
            PowerUtil.message(player, "\u00a7c\u00a7lDischarging... \u00a76" + display + "%");
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + player.height * 0.5D, player.posZ,
                    (int) (8.0F + 12.0F * percent), radius * 0.4D, 0.5D, radius * 0.4D, 0.1D);
            PowerUtil.sound(world, player, SoundEvents.ENTITY_LIGHTNING_THUNDER, 0.3F, 1.5F);
            for (EntityLivingBase target : PowerUtil.getLivingAround(player, radius)) {
                target.hurtResistantTime = 0;
                CompoundVEffect.powerHurt(target, source, damage);
                PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, target.posX, target.posY + target.height * 0.5D, target.posZ,
                        3, 0.2D, 0.2D, 0.2D, 0.1D);
            }
        } else {
            float focusDamage = (float) Config.powerplexFocusDamage * percent;
            focus.hurtResistantTime = 0;
            CompoundVEffect.powerHurt(focus, source, focusDamage);
            PowerUtil.message(player, "\u00a7b\u00a7lChanneling... \u00a76" + display + "%");
            Vec3d from = new Vec3d(player.posX, player.posY + player.height * 0.6D, player.posZ);
            Vec3d to = new Vec3d(focus.posX, focus.posY + focus.height * 0.5D, focus.posZ);
            PowerUtil.particleLine(world, EnumParticleTypes.CRIT_MAGIC, from, to, 0.33D);
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, focus.posX, focus.posY + focus.height * 0.5D, focus.posZ,
                    6, 0.2D, 0.3D, 0.2D, 0.1D);
            PowerUtil.sound(world, focus, SoundEvents.ENTITY_LIGHTNING_THUNDER, 0.4F, 1.8F);
        }
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return super.getStrengthMultiplier(amplifier) * 1.75D;
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.8D;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            clearCharge(entity.getUniqueID());
        }
    }
}
