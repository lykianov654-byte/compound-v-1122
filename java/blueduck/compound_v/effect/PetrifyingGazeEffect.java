package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Passive: whatever the holder looks straight at is frozen in place, and cannot use powers either. */
public class PetrifyingGazeEffect extends CompoundVEffect {
    public static final String PETRIFIED_TAG = "compound_v_petrified_until";
    private static final Map<UUID, EntityLivingBase> gazeTargetEntity = new ConcurrentHashMap<UUID, EntityLivingBase>();

    public PetrifyingGazeEffect() {
        super("petrifying_gaze");
    }

    /** True while an entity is frozen by a gaze (the flag expires by itself a few ticks after the gaze ends). */
    public static boolean isPetrified(EntityLivingBase entity) {
        return entity.getEntityData().getLong(PETRIFIED_TAG) > entity.world.getTotalWorldTime();
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.8D;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        UUID uuid = player.getUniqueID();
        double gazeRange = Config.petrifyingGazeRange;
        Vec3d eyePos = player.getPositionEyes(1.0F);
        Vec3d lookDir = player.getLookVec();

        EntityLivingBase prev = gazeTargetEntity.get(uuid);
        if (prev != null && (!prev.isEntityAlive() || prev.isDead)) {
            prev = null;
        }
        if (prev != null) {
            double dist = prev.getDistance(player);
            Vec3d center = new Vec3d(prev.posX, prev.posY + prev.height * 0.5D, prev.posZ);
            double dot = lookDir.dotProduct(center.subtract(eyePos).normalize());
            if (dot > 0.94D && dist <= gazeRange && player.canEntityBeSeen(prev)) {
                this.applyPetrify(player, prev, world);
                return;
            }
            this.unfreeze(prev, world);
            gazeTargetEntity.remove(uuid);
        }

        EntityLivingBase best = null;
        double bestDot = 0.985D;
        for (EntityLivingBase candidate : PowerUtil.getLivingAround(player, gazeRange)) {
            if (candidate instanceof EntityPlayer && !Config.petrifyingGazeAffectsPlayers) {
                continue;
            }
            Vec3d center = new Vec3d(candidate.posX, candidate.posY + candidate.height * 0.5D, candidate.posZ);
            double dot = lookDir.dotProduct(center.subtract(eyePos).normalize());
            if (dot > bestDot && player.canEntityBeSeen(candidate)) {
                bestDot = dot;
                best = candidate;
            }
        }
        if (best != null) {
            gazeTargetEntity.put(uuid, best);
            PowerUtil.sound(world, player, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.5F, 0.3F);
            this.applyPetrify(player, best, world);
        }
    }

    private void applyPetrify(EntityPlayerMP player, EntityLivingBase target, WorldServer world) {
        target.motionX = 0.0D;
        target.motionZ = 0.0D;
        if (target.onGround) {
            target.motionY = 0.0D;
        }
        target.velocityChanged = true;
        if (target instanceof EntityLiving) {
            EntityLiving mob = (EntityLiving) target;
            mob.getNavigator().clearPath();
            mob.setAttackTarget(null);
        }
        target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 5, 255, false, false));
        target.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 5, 128, false, false));
        target.getEntityData().setLong(PETRIFIED_TAG, world.getTotalWorldTime() + 6L);
        if (player.ticksExisted % 3 == 0) {
            PowerUtil.dust(world, target.posX, target.posY + target.height * 0.5D, target.posZ, 0.5F, 0.5F, 0.5F, 4, 0.4D, 0.5D, 0.4D);
        }
        if (player.ticksExisted % 8 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.CLOUD, target.posX, target.posY + target.height * 0.3D, target.posZ,
                    2, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        if (player.ticksExisted % 20 == 0) {
            PowerUtil.sound(world, target, SoundEvents.BLOCK_NOTE_CHIME, 0.3F, 0.5F);
        }
    }

    private void unfreeze(EntityLivingBase target, WorldServer world) {
        target.getEntityData().removeTag(PETRIFIED_TAG);
        PowerUtil.particles(world, EnumParticleTypes.CLOUD, target.posX, target.posY + target.height * 0.5D, target.posZ,
                10, 0.3D, 0.4D, 0.3D, 0.1D);
        PowerUtil.sound(world, target, SoundEvents.BLOCK_STONE_BREAK, 0.5F, 0.8F);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            EntityLivingBase target = gazeTargetEntity.remove(entity.getUniqueID());
            if (target != null && target.isEntityAlive() && entity.world instanceof WorldServer) {
                this.unfreeze(target, (WorldServer) entity.world);
            }
        }
    }
}
