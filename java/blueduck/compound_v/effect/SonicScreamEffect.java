package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Press the key to charge a scream (1.5 s), then it blasts everything in a 45-degree cone in front of you. */
public class SonicScreamEffect extends CompoundVEffect {
    private static final int CHARGE_TICKS = 30;
    private static final double RANGE = 15.0D;
    private static final double CONE_HALF_ANGLE = 45.0D;
    private static final Map<UUID, Integer> chargingTicks = new ConcurrentHashMap<UUID, Integer>();
    private static final Map<UUID, Long> cooldownUntil = new ConcurrentHashMap<UUID, Long>();

    public SonicScreamEffect() {
        super("sonic_scream");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        long cdEnd = cooldownUntil.containsKey(uuid) ? cooldownUntil.get(uuid) : 0L;
        if (world.getTotalWorldTime() < cdEnd) {
            PowerUtil.message(player, "\u00a77Sonic Scream cooldown: " + ((cdEnd - world.getTotalWorldTime() + 19L) / 20L) + "s");
            PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ, 5, 0.3D, 0.3D, 0.3D, 0.01D);
            return;
        }
        if (chargingTicks.containsKey(uuid)) {
            chargingTicks.remove(uuid);
            PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ, 8, 0.3D, 0.5D, 0.3D, 0.02D);
        } else {
            chargingTicks.put(uuid, 0);
            PowerUtil.sound(world, player, SoundEvents.ENTITY_WITHER_AMBIENT, 0.8F, 1.2F);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        UUID uuid = player.getUniqueID();
        Integer ticks = chargingTicks.get(uuid);
        if (ticks == null) {
            return;
        }
        ticks++;
        chargingTicks.put(uuid, ticks);
        float progress = Math.min(1.0F, (float) ticks / CHARGE_TICKS);
        PowerUtil.message(player, "\u00a76\u00a7lSonic Scream charging: " + (int) (progress * 100.0F) + "%");
        if (ticks % 3 == 0) {
            double spread = 0.3D + progress * 0.4D;
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + 1.5D, player.posZ,
                    (int) (1.0F + progress * 8.0F), spread, 0.4D, spread, 0.02D);
        }
        if (progress > 0.66F && ticks % 5 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.SPELL_WITCH, player.posX, player.posY + 1.0D, player.posZ, 1, 0.3D, 0.2D, 0.3D, 0.0D);
        }
        if (ticks == 8) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_WITHER_AMBIENT, 0.6F, 0.7F);
        }
        if (ticks == 18) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_WITHER_AMBIENT, 0.8F, 1.0F);
        }
        if (ticks >= CHARGE_TICKS) {
            this.fireScream(player, world);
            chargingTicks.remove(uuid);
            cooldownUntil.put(uuid, world.getTotalWorldTime() + Config.sonicScreamCooldownTicks);
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    private void fireScream(EntityPlayerMP player, WorldServer world) {
        Vec3d lookDir = player.getLookVec();
        Vec3d eyePos = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        double cosThreshold = Math.cos(Math.toRadians(CONE_HALF_ANGLE));
        PowerUtil.sound(world, player, SoundEvents.ENTITY_ENDERDRAGON_GROWL, 1.5F, 1.0F);
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, RANGE)) {
            Vec3d toTarget = new Vec3d(target.posX, target.posY + target.height / 2.0F, target.posZ).subtract(eyePos);
            double dist = toTarget.lengthVector();
            if (dist > RANGE || dist < 0.5D) {
                continue;
            }
            Vec3d dir = toTarget.normalize();
            if (dir.dotProduct(lookDir) < cosThreshold) {
                continue;
            }
            float falloff = 1.0F - (float) (dist / RANGE) * 0.4F;
            float dmg = (float) Config.sonicScreamDamage * falloff;
            if (target instanceof EntityPlayer) {
                dmg *= (float) Config.sonicScreamPlayerDamageMult;
            }
            target.hurtResistantTime = 0;
            target.attackEntityFrom(DamageSource.causeMobDamage(player), dmg);
            double knockScale = 2.0D - dist / RANGE;
            target.addVelocity(dir.x * knockScale, 0.4D * knockScale, dir.z * knockScale);
            target.velocityChanged = true;
            target.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 120, 0, false, true));
            PowerUtil.particles(world, EnumParticleTypes.SPELL_WITCH, target.posX, target.posY + target.height / 2.0F, target.posZ,
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        for (int i = 0; i < 40; i++) {
            double radYaw = Math.toRadians(player.rotationYaw + (player.getRNG().nextDouble() - 0.5D) * CONE_HALF_ANGLE * 2.0D);
            double radPitch = Math.toRadians(player.rotationPitch + (player.getRNG().nextDouble() - 0.5D) * CONE_HALF_ANGLE * 2.0D);
            double dist = 2.0D + player.getRNG().nextDouble() * 13.0D;
            double px = eyePos.x - Math.sin(radYaw) * Math.cos(radPitch) * dist;
            double py = eyePos.y - Math.sin(radPitch) * dist;
            double pz = eyePos.z + Math.cos(radYaw) * Math.cos(radPitch) * dist;
            PowerUtil.particles(world, EnumParticleTypes.SPELL_WITCH, px, py, pz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + 1.0D, player.posZ, 20, 0.5D, 0.5D, 0.5D, 0.1D);
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return super.getStrengthMultiplier(amplifier) * 1.5D;
    }

    @Override
    public double getKnockbackReduction(int amplifier) {
        return super.getKnockbackReduction(amplifier) * 0.6D;
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        chargingTicks.remove(entity.getUniqueID());
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            chargingTicks.remove(entity.getUniqueID());
            cooldownUntil.remove(entity.getUniqueID());
        }
    }
}
