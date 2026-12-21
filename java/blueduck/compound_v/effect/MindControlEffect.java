package blueduck.compound_v.effect;

import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Look at a mob and press the key: it turns on the nearest other mob. */
public class MindControlEffect extends CompoundVEffect {
    private static final double RANGE = 32.0D;
    private static final double MOB_SEARCH_RANGE = 24.0D;
    private static final int COOLDOWN_TICKS = 200;
    private static final Map<UUID, Long> cooldownMap = new ConcurrentHashMap<UUID, Long>();

    public MindControlEffect() {
        super("mind_control");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        long now = world.getTotalWorldTime();
        long lastUse = cooldownMap.containsKey(uuid) ? cooldownMap.get(uuid) : -COOLDOWN_TICKS;
        if (now - lastUse < COOLDOWN_TICKS) {
            PowerUtil.message(player, "Mind Control on cooldown: " + ((COOLDOWN_TICKS - (now - lastUse)) / 20L) + "s");
            return;
        }
        EntityLiving target = this.getTargetedMob(player);
        if (target == null) {
            PowerUtil.message(player, "No mob targeted");
            return;
        }
        EntityLiving nearest = this.findNearestOther(target);
        if (nearest == null) {
            PowerUtil.sound(world, target, SoundEvents.BLOCK_NOTE_BASS, 0.5F, 1.5F);
            PowerUtil.message(player, "No hostile mobs nearby for target to attack");
            return;
        }
        target.setAttackTarget(nearest);
        cooldownMap.put(uuid, now);
        double headY = target.posY + target.height;
        PowerUtil.particles(world, EnumParticleTypes.VILLAGER_ANGRY, target.posX, headY, target.posZ, 30, 0.3D, 0.3D, 0.3D, 0.5D);
        PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, target.posX, headY + 0.5D, target.posZ, 15, 0.3D, 0.3D, 0.3D, 0.3D);
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d end = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
        Vec3d dir = end.subtract(start);
        double length = dir.lengthVector();
        Vec3d norm = dir.normalize();
        for (double d = 1.0D; d < length; d += 1.0D) {
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, start.x + norm.x * d, start.y + norm.y * d, start.z + norm.z * d,
                    1, 0.05D, 0.05D, 0.05D, 0.0D);
        }
        PowerUtil.sound(world, target, SoundEvents.BLOCK_BREWING_STAND_BREW, 1.0F, 0.8F);
        PowerUtil.message(player, "Mind controlled!");
    }

    private EntityLiving getTargetedMob(EntityPlayerMP player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        Vec3d end = eye.addVector(look.x * RANGE, look.y * RANGE, look.z * RANGE);
        AxisAlignedBB box = player.getEntityBoundingBox().expand(look.x * RANGE, look.y * RANGE, look.z * RANGE).grow(1.0D);
        double closest = RANGE;
        EntityLiving best = null;
        for (Entity e : player.world.getEntitiesWithinAABBExcludingEntity(player, box)) {
            if (!(e instanceof EntityLiving) || !e.isEntityAlive()) {
                continue;
            }
            RayTraceResult hit = e.getEntityBoundingBox().grow(0.3D).calculateIntercept(eye, end);
            if (hit != null) {
                double dist = eye.distanceTo(hit.hitVec);
                if (dist < closest) {
                    closest = dist;
                    best = (EntityLiving) e;
                }
            }
        }
        return best;
    }

    private EntityLiving findNearestOther(EntityLiving controlled) {
        List<EntityLiving> list = controlled.world.getEntitiesWithinAABB(EntityLiving.class,
                controlled.getEntityBoundingBox().grow(MOB_SEARCH_RANGE));
        double closest = Double.MAX_VALUE;
        EntityLiving best = null;
        for (EntityLiving mob : list) {
            if (mob == controlled || !mob.isEntityAlive()) {
                continue;
            }
            double dist = mob.getDistance(controlled);
            if (dist < closest) {
                closest = dist;
                best = mob;
            }
        }
        return best;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            cooldownMap.remove(entity.getUniqueID());
        }
    }
}
