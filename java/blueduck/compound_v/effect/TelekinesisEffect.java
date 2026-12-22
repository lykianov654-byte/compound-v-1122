package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hold the key to grab what you look at (mobs, items, projectiles) and carry it in front of you.
 * Scroll changes the distance. Release to launch it (sneak + release to drop it gently).
 */
public class TelekinesisEffect extends CompoundVEffect {
    public static final String HELD_TAG = "CompoundVTKHeldUntil";
    private static final Map<UUID, TkState> stateMap = new ConcurrentHashMap<UUID, TkState>();
    private static final Map<UUID, Double> holdDistance = new ConcurrentHashMap<UUID, Double>();

    public TelekinesisEffect() {
        super("telekinesis");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    private static TkState state(UUID uuid) {
        TkState s = stateMap.get(uuid);
        if (s == null) {
            s = new TkState();
            stateMap.put(uuid, s);
        }
        return s;
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        if (!arePowersSuppressed(player)) {
            state(player.getUniqueID()).lastHeldTick = player.getServerWorld().getTotalWorldTime();
        }
    }

    @Override
    public boolean usesScrollWheel() {
        return true;
    }

    @Override
    public boolean usesScroll(EntityPlayerMP player) {
        TkState s = stateMap.get(player.getUniqueID());
        return s != null && s.held != null;
    }

    @Override
    public void scrollAdjust(EntityPlayerMP player, int amplifier, int dir) {
        UUID uuid = player.getUniqueID();
        double cur = holdDistance.containsKey(uuid) ? holdDistance.get(uuid) : Config.telekinesisHoldDistance;
        double next = Math.max(Config.telekinesisScrollMinDistance, Math.min(Config.telekinesisScrollMaxDistance, cur + dir));
        holdDistance.put(uuid, next);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity)) {
            if (entity instanceof EntityPlayer && entity.world instanceof WorldServer) {
                releaseAndRestore((WorldServer) entity.world, entity.getUniqueID());
            }
            return;
        }
        if (!(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        UUID uuid = player.getUniqueID();
        TkState s = state(uuid);
        long now = world.getTotalWorldTime();
        boolean held = now - s.lastHeldTick <= 3L;

        if (held) {
            if (s.held == null && now >= s.acquireCooldown) {
                Entity target = raycastEntity(player, Config.telekinesisRange);
                if (target != null && canGrab(player, target)) {
                    s.held = target.getUniqueID();
                    s.holdTicks = 0;
                    holdDistance.put(uuid, Config.telekinesisHoldDistance);
                    PowerUtil.sound(world, player, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.7F, 1.4F);
                }
            }
            if (s.held != null) {
                Entity e = world.getEntityFromUuid(s.held);
                if (e != null && e.isEntityAlive() && e.getDistance(player) <= Config.telekinesisRange * 1.6D) {
                    if (e instanceof EntityItem) {
                        this.pullItemToPlayer(player, (EntityItem) e, world);
                        if (e.isEntityAlive()) {
                            s.holdTicks++;
                        } else {
                            s.held = null;
                        }
                    } else {
                        this.steerHeld(player, e, world);
                        s.holdTicks++;
                    }
                } else {
                    unhold(e);
                    s.held = null;
                }
            }
        } else if (s.held != null) {
            Entity e = world.getEntityFromUuid(s.held);
            if (e != null && e.isEntityAlive()) {
                boolean inLaunchRange = e.getDistance(player) <= Config.telekinesisLaunchRange;
                if (!player.isSneaking() && inLaunchRange) {
                    this.launch(player, e, world);
                } else {
                    this.gentleDrop(e, world);
                }
            }
            s.held = null;
            s.acquireCooldown = now + 4L;
        }
    }

    private static boolean canGrab(EntityPlayerMP player, Entity target) {
        if (target == player) {
            return false;
        }
        if (target instanceof EntityPlayer && !Config.telekinesisGrabsPlayers) {
            return false;
        }
        return target instanceof EntityLivingBase || target instanceof EntityItem || PowerUtil.isProjectile(target);
    }

    private static void unhold(Entity e) {
        if (e != null) {
            e.setNoGravity(false);
            e.getEntityData().removeTag(HELD_TAG);
        }
    }

    private void steerHeld(EntityPlayerMP player, Entity target, WorldServer world) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        double dist = holdDistance.containsKey(player.getUniqueID()) ? holdDistance.get(player.getUniqueID()) : Config.telekinesisHoldDistance;
        Vec3d holdPoint = eye.add(look.scale(dist));
        Vec3d center = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
        Vec3d desired = holdPoint.subtract(center).scale(Config.telekinesisHoldStrength);
        double maxSpeed = 2.0D;
        if (desired.lengthVector() > maxSpeed) {
            desired = desired.normalize().scale(maxSpeed);
        }
        target.motionX = desired.x;
        target.motionY = desired.y;
        target.motionZ = desired.z;
        target.velocityChanged = true;
        target.fallDistance = 0.0F;
        target.setNoGravity(true);
        target.getEntityData().setLong(HELD_TAG, world.getTotalWorldTime() + 5L);
        if (target.ticksExisted % 2 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, target.posX, target.posY + target.height * 0.5D, target.posZ,
                    3, 0.3D, 0.3D, 0.3D, 0.02D);
        }
    }

    private void launch(EntityPlayerMP player, Entity target, WorldServer world) {
        if (target instanceof EntityItem) {
            this.gentleDrop(target, world);
            return;
        }
        Vec3d look = player.getLookVec();
        double force = Config.telekinesisLaunchForce;
        unhold(target);
        target.motionX = look.x * force;
        target.motionY = look.y * force + 0.2D;
        target.motionZ = look.z * force;
        target.velocityChanged = true;
        target.fallDistance = 0.0F;
        if (target instanceof IProjectile) {
            if (target instanceof EntityArrow) {
                ((EntityArrow) target).shootingEntity = player;
            }
            ((IProjectile) target).shoot(look.x, look.y, look.z, (float) Math.max(1.0D, force), 0.2F);
        } else if (Config.telekinesisLaunchDamage > 0.0D && target instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) target;
            living.hurtResistantTime = 0;
            CompoundVEffect.powerHurt(living, DamageSource.causePlayerDamage(player), (float) Config.telekinesisLaunchDamage);
        }
        PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_NORMAL, target.posX, target.posY + target.height * 0.5D, target.posZ,
                12, 0.2D, 0.2D, 0.2D, 0.05D);
        PowerUtil.sound(world, target, SoundEvents.ENTITY_ENDERDRAGON_FLAP, 1.0F, 0.7F);
    }

    private void pullItemToPlayer(EntityPlayerMP player, EntityItem item, WorldServer world) {
        item.setNoGravity(true);
        item.setNoPickupDelay();
        Vec3d toPlayer = new Vec3d(player.posX, player.posY + 0.4D, player.posZ)
                .subtract(new Vec3d(item.posX, item.posY, item.posZ));
        double dist = toPlayer.lengthVector();
        if (dist < 0.6D) {
            item.onCollideWithPlayer(player);
            return;
        }
        Vec3d vel = toPlayer.normalize().scale(Math.min(1.2D, dist * Config.telekinesisHoldStrength + 0.3D));
        item.motionX = vel.x;
        item.motionY = vel.y;
        item.motionZ = vel.z;
        item.velocityChanged = true;
        if (item.ticksExisted % 3 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, item.posX, item.posY + 0.2D, item.posZ, 2, 0.1D, 0.1D, 0.1D, 0.0D);
        }
    }

    private void gentleDrop(Entity target, WorldServer world) {
        unhold(target);
        target.motionX = 0.0D;
        target.motionY = -0.05D;
        target.motionZ = 0.0D;
        target.fallDistance = 0.0F;
        target.velocityChanged = true;
        PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, target.posX, target.posY + target.height * 0.5D, target.posZ,
                6, 0.2D, 0.2D, 0.2D, 0.02D);
        PowerUtil.sound(world, target, SoundEvents.BLOCK_NOTE_CHIME, 0.5F, 1.2F);
    }

    private static void releaseAndRestore(WorldServer world, UUID uuid) {
        TkState s = stateMap.get(uuid);
        if (s != null && s.held != null) {
            unhold(world.getEntityFromUuid(s.held));
            s.held = null;
        }
    }

    private static Entity raycastEntity(EntityPlayerMP player, double range) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        Vec3d end = eye.addVector(look.x * range, look.y * range, look.z * range);
        AxisAlignedBB box = player.getEntityBoundingBox().expand(look.x * range, look.y * range, look.z * range).grow(2.0D);
        Entity best = null;
        double closest = range + 1.0D;
        for (Entity e : player.world.getEntitiesWithinAABBExcludingEntity(player, box)) {
            if (!e.isEntityAlive() || !(e instanceof EntityLivingBase || e instanceof EntityItem || PowerUtil.isProjectile(e))) {
                continue;
            }
            RayTraceResult hit = e.getEntityBoundingBox().grow(0.35D).calculateIntercept(eye, end);
            if (hit != null) {
                double dist = eye.distanceTo(hit.hitVec);
                if (dist < closest) {
                    closest = dist;
                    best = e;
                }
            }
        }
        return best;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            if (entity.world instanceof WorldServer) {
                releaseAndRestore((WorldServer) entity.world, entity.getUniqueID());
            }
            stateMap.remove(entity.getUniqueID());
            holdDistance.remove(entity.getUniqueID());
        }
    }

    private static class TkState {
        UUID held;
        long lastHeldTick = -100L;
        int holdTicks;
        long acquireCooldown;
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        if (entity.world instanceof WorldServer) {
            releaseAndRestore((WorldServer) entity.world, entity.getUniqueID());
        }
    }
}
