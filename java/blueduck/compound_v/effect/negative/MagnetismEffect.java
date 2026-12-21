package blueduck.compound_v.effect.negative;

import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Failure: items and XP fly towards you, enemy projectiles curve into you, and mobs get pulled in. */
public class MagnetismEffect extends BadCompoundVEffect {
    private static final double ITEM_RANGE = 16.0D;
    private static final double PROJECTILE_RANGE = 12.0D;
    private static final double ENTITY_PULL_RANGE = 8.0D;
    private static final double ITEM_PULL_STRENGTH = 0.08D;
    private static final double PROJECTILE_CURVE_STRENGTH = 0.15D;
    private static final double ENTITY_PULL_STRENGTH = 0.02D;

    public MagnetismEffect() {
        super("magnetism");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        Vec3d center = new Vec3d(entity.posX, entity.posY + entity.height * 0.5D, entity.posZ);
        if (entity instanceof EntityPlayer) {
            List<Entity> loot = entity.world.getEntitiesWithinAABBExcludingEntity(entity, entity.getEntityBoundingBox().grow(ITEM_RANGE));
            for (Entity e : loot) {
                if (e instanceof EntityItem || e instanceof EntityXPOrb) {
                    Vec3d toEntity = center.subtract(new Vec3d(e.posX, e.posY, e.posZ)).normalize();
                    double dist = e.getDistance(entity);
                    double strength = ITEM_PULL_STRENGTH * (1.0D + (ITEM_RANGE - dist) / ITEM_RANGE);
                    e.motionX += toEntity.x * strength;
                    e.motionY += toEntity.y * strength;
                    e.motionZ += toEntity.z * strength;
                    e.velocityChanged = true;
                }
            }
        }
        List<Entity> projectiles = entity.world.getEntitiesWithinAABBExcludingEntity(entity, entity.getEntityBoundingBox().grow(PROJECTILE_RANGE));
        for (Entity e : projectiles) {
            if (!PowerUtil.isProjectile(e) || PowerUtil.getProjectileOwner(e) == entity) {
                continue;
            }
            Vec3d toEntity = new Vec3d(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ)
                    .subtract(new Vec3d(e.posX, e.posY, e.posZ)).normalize();
            Vec3d vel = new Vec3d(e.motionX, e.motionY, e.motionZ);
            double speed = vel.lengthVector();
            if (speed < 0.01D) {
                continue;
            }
            Vec3d newVel = vel.normalize().add(toEntity.scale(PROJECTILE_CURVE_STRENGTH)).normalize().scale(speed);
            e.motionX = newVel.x;
            e.motionY = newVel.y;
            e.motionZ = newVel.z;
            e.velocityChanged = true;
            if (entity.ticksExisted % 4 == 0) {
                PowerUtil.particles(entity.world, EnumParticleTypes.CRIT_MAGIC, e.posX, e.posY, e.posZ, 1, 0.05D, 0.05D, 0.05D, 0.02D);
            }
        }
        for (EntityLivingBase target : PowerUtil.getLivingAround(entity, ENTITY_PULL_RANGE)) {
            Vec3d toEntity = center.subtract(new Vec3d(target.posX, target.posY, target.posZ)).normalize();
            target.motionX += toEntity.x * ENTITY_PULL_STRENGTH;
            target.motionY += toEntity.y * ENTITY_PULL_STRENGTH;
            target.motionZ += toEntity.z * ENTITY_PULL_STRENGTH;
            target.velocityChanged = true;
        }
        if (entity.ticksExisted % 6 == 0) {
            for (int i = 0; i < 3; i++) {
                double angle = entity.getRNG().nextDouble() * Math.PI * 2.0D;
                double radius = 2.0D + entity.getRNG().nextDouble() * 3.0D;
                PowerUtil.dust(entity.world, entity.posX + Math.cos(angle) * radius, entity.posY + 0.5D + entity.getRNG().nextDouble() * 1.5D,
                        entity.posZ + Math.sin(angle) * radius, 0.6F, 0.6F, 0.65F, 1, 0.0D, 0.0D, 0.0D);
            }
        }
        if (entity.ticksExisted % 60 == 0) {
            PowerUtil.sound(entity.world, entity, SoundEvents.BLOCK_NOTE_CHIME, 0.15F, 0.5F);
        }
    }
}
