package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hold the key on someone to lock on; projectiles you fire then curve towards the locked target. */
public class AimlockEffect extends CompoundVEffect {
    private static final int TOGGLE_COOLDOWN = 8;
    private static final Map<UUID, UUID> lockedTargets = new ConcurrentHashMap<UUID, UUID>();
    private static final Map<UUID, Long> nextToggleAllowed = new ConcurrentHashMap<UUID, Long>();
    private static final Map<UUID, UUID> homingProjectiles = new ConcurrentHashMap<UUID, UUID>();
    private static final Set<UUID> homingBlocklist = ConcurrentHashMap.newKeySet();

    public AimlockEffect() {
        super("aimlock");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        if (arePowersSuppressed(player)) {
            return;
        }
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        long now = world.getTotalWorldTime();
        Long allowed = nextToggleAllowed.get(uuid);
        if (allowed != null && now < allowed) {
            return;
        }
        EntityLivingBase target = PowerUtil.getLookTarget(player, Config.aimlockRange);
        if (target != null) {
            UUID prev = lockedTargets.get(uuid);
            if (prev != null && prev.equals(target.getUniqueID())) {
                return;
            }
            lockedTargets.put(uuid, target.getUniqueID());
            nextToggleAllowed.put(uuid, now + TOGGLE_COOLDOWN);
            PowerUtil.message(player, "\u00a7c\u00a7l+ Locked: \u00a7f" + target.getName());
            PowerUtil.sound(world, player, SoundEvents.BLOCK_NOTE_PLING, 0.6F, 1.6F);
            PowerUtil.particles(world, EnumParticleTypes.CRIT, target.posX, target.posY + target.height + 0.3D, target.posZ,
                    8, 0.2D, 0.2D, 0.2D, 0.02D);
        } else if (lockedTargets.remove(uuid) != null) {
            nextToggleAllowed.put(uuid, now + TOGGLE_COOLDOWN);
            PowerUtil.message(player, "\u00a77+ Target cleared");
            PowerUtil.sound(world, player, SoundEvents.BLOCK_NOTE_BASS, 0.4F, 0.8F);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        UUID targetId = lockedTargets.get(player.getUniqueID());
        if (targetId == null) {
            return;
        }
        Entity target = findEntity(player.getServerWorld(), targetId);
        if (target instanceof EntityLivingBase && target.isEntityAlive()
                && target.getDistance(player) <= Config.aimlockRange * 1.5D) {
            if (player.ticksExisted % 4 == 0) {
                PowerUtil.particles(player.getServerWorld(), EnumParticleTypes.CRIT, target.posX, target.posY + target.height + 0.3D,
                        target.posZ, 2, 0.15D, 0.05D, 0.15D, 0.0D);
            }
            return;
        }
        lockedTargets.remove(player.getUniqueID());
    }

    private static Entity findEntity(WorldServer world, UUID id) {
        return world.getEntityFromUuid(id);
    }

    public static UUID getLockedTarget(UUID playerId) {
        return lockedTargets.get(playerId);
    }

    public static void stopHoming(UUID projectileId) {
        homingProjectiles.remove(projectileId);
        homingBlocklist.add(projectileId);
        if (homingBlocklist.size() > 4096) {
            homingBlocklist.clear();
        }
    }

    /** Called every server tick for every world. */
    public static void tickHomingProjectiles(WorldServer world) {
        double turn = Config.aimlockHomingStrength;
        if (turn <= 0.0D) {
            return;
        }
        if (!lockedTargets.isEmpty()) {
            for (Map.Entry<UUID, UUID> lock : lockedTargets.entrySet()) {
                Entity shooterEnt = findEntity(world, lock.getKey());
                if (!(shooterEnt instanceof EntityPlayer)) {
                    continue;
                }
                EntityPlayer shooter = (EntityPlayer) shooterEnt;
                if (arePowersSuppressed(shooter) || !shooter.isPotionActive(ModPotions.AIMLOCK)) {
                    continue;
                }
                UUID targetId = lock.getValue();
                if (targetId == null || targetId.equals(shooter.getUniqueID())) {
                    continue;
                }
                List<Entity> nearby = world.getEntitiesWithinAABB(Entity.class, shooter.getEntityBoundingBox().grow(24.0D));
                for (Entity projectile : nearby) {
                    if (projectile.isEntityAlive() && PowerUtil.isProjectile(projectile)
                            && shooter.equals(PowerUtil.getProjectileOwner(projectile))
                            && !homingBlocklist.contains(projectile.getUniqueID())) {
                        homingProjectiles.putIfAbsent(projectile.getUniqueID(), targetId);
                    }
                }
            }
        }
        if (homingProjectiles.isEmpty()) {
            return;
        }
        List<UUID> finished = new ArrayList<UUID>();
        for (Map.Entry<UUID, UUID> entry : homingProjectiles.entrySet()) {
            Entity projectile = findEntity(world, entry.getKey());
            Entity targetEnt = findEntity(world, entry.getValue());
            if (projectile == null || !projectile.isEntityAlive() || !(targetEnt instanceof EntityLivingBase) || !targetEnt.isEntityAlive()) {
                finished.add(entry.getKey());
                continue;
            }
            Vec3d motion = new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ);
            double speed = motion.lengthVector();
            if (speed < 0.001D) {
                if (projectile instanceof EntityArrow) {
                    projectile.setNoGravity(false);
                }
                homingBlocklist.add(entry.getKey());
                finished.add(entry.getKey());
                continue;
            }
            Vec3d aimPoint = new Vec3d(targetEnt.posX, targetEnt.posY + targetEnt.height * 0.5D, targetEnt.posZ);
            Vec3d toTarget = aimPoint.subtract(new Vec3d(projectile.posX, projectile.posY, projectile.posZ)).normalize();
            Vec3d newDir = motion.normalize().scale(1.0D - turn).add(toTarget.scale(turn)).normalize();
            Vec3d newMotion = newDir.scale(speed);
            projectile.motionX = newMotion.x;
            projectile.motionY = newMotion.y;
            projectile.motionZ = newMotion.z;
            projectile.velocityChanged = true;
            if (projectile instanceof EntityArrow) {
                projectile.setNoGravity(true);
            }
            double horiz = Math.sqrt(newMotion.x * newMotion.x + newMotion.z * newMotion.z);
            projectile.rotationYaw = (float) (Math.atan2(newMotion.x, newMotion.z) * (180.0D / Math.PI));
            projectile.rotationPitch = (float) (Math.atan2(newMotion.y, horiz) * (180.0D / Math.PI));
            projectile.prevRotationYaw = projectile.rotationYaw;
            projectile.prevRotationPitch = projectile.rotationPitch;
            world.spawnParticle(EnumParticleTypes.CRIT, projectile.posX, projectile.posY, projectile.posZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        for (UUID id : finished) {
            homingProjectiles.remove(id);
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            lockedTargets.remove(entity.getUniqueID());
            nextToggleAllowed.remove(entity.getUniqueID());
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        lockedTargets.remove(entity.getUniqueID());
    }
}
