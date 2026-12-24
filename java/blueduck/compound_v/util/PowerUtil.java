package blueduck.compound_v.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;

/** Small helpers shared by the powers. */
public final class PowerUtil {
    private PowerUtil() {
    }

    /** The living entity under the crosshair within {@code range} blocks (ignores walls, like the original). */
    public static EntityLivingBase getLookTarget(EntityLivingBase source, double range) {
        Vec3d eye = source.getPositionEyes(1.0F);
        Vec3d look = source.getLookVec();
        Vec3d end = eye.addVector(look.x * range, look.y * range, look.z * range);
        AxisAlignedBB box = source.getEntityBoundingBox().expand(look.x * range, look.y * range, look.z * range).grow(1.0D);
        EntityLivingBase best = null;
        double closest = range + 1.0D;
        List<Entity> entities = source.world.getEntitiesWithinAABBExcludingEntity(source, box);
        for (Entity e : entities) {
            if (!(e instanceof EntityLivingBase) || !e.isEntityAlive()) {
                continue;
            }
            AxisAlignedBB bb = e.getEntityBoundingBox().grow(0.3D);
            RayTraceResult hit = bb.calculateIntercept(eye, end);
            double dist;
            if (hit != null) {
                dist = eye.distanceTo(hit.hitVec);
            } else if (bb.contains(eye)) {
                dist = 0.0D;
            } else {
                continue;
            }
            if (dist < closest) {
                closest = dist;
                best = (EntityLivingBase) e;
            }
        }
        return best;
    }

    /** Living entities within a sphere of {@code radius} around {@code center}, excluding it. */
    public static List<EntityLivingBase> getLivingAround(Entity center, double radius) {
        List<EntityLivingBase> result = new ArrayList<EntityLivingBase>();
        List<EntityLivingBase> list = center.world.getEntitiesWithinAABB(EntityLivingBase.class,
                center.getEntityBoundingBox().grow(radius));
        for (EntityLivingBase e : list) {
            if (e != center && e.isEntityAlive() && e.getDistance(center) <= radius) {
                result.add(e);
            }
        }
        return result;
    }

    /** Pushes {@code target} away from {@code from}. */
    public static void knockAway(Entity from, Entity target, double horizontal, double vertical) {
        double dx = target.posX - from.posX;
        double dz = target.posZ - from.posZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4D) {
            dx = 1.0D;
            dz = 0.0D;
            len = 1.0D;
        }
        target.motionX = dx / len * horizontal;
        target.motionY = vertical;
        target.motionZ = dz / len * horizontal;
        target.velocityChanged = true;
    }

    public static void message(EntityPlayer player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    /** Action-bar message from a translation key: it is shown in the language chosen in the player's game. */
    public static void msg(EntityPlayer player, String key, Object... args) {
        player.sendStatusMessage(new TextComponentTranslation(key, args), true);
    }

    public static void particles(World world, EnumParticleTypes type, double x, double y, double z,
                                 int count, double dx, double dy, double dz, double speed) {
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(type, x, y, z, count, dx, dy, dz, speed);
        }
    }

    public static void sound(World world, Entity at, SoundEvent sound, float volume, float pitch) {
        world.playSound(null, at.posX, at.posY, at.posZ, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void sound(World world, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
        world.playSound(null, x, y, z, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    /** Draws a line of particles between two points. */
    public static void particleLine(World world, EnumParticleTypes type, Vec3d from, Vec3d to, double spacing) {
        Vec3d dir = to.subtract(from);
        double len = dir.lengthVector();
        int steps = Math.max(1, (int) (len / spacing));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            particles(world, type, from.x + dir.x * t, from.y + dir.y * t, from.z + dir.z * t, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    /** Coloured "dust" (redstone) particles: 1.12.2 takes the colour from the offsets when the count is 0. */
    public static void dust(World world, double x, double y, double z, float r, float g, float b,
                            int count, double spreadX, double spreadY, double spreadZ) {
        if (!(world instanceof WorldServer)) {
            return;
        }
        WorldServer ws = (WorldServer) world;
        java.util.Random rand = world.rand;
        for (int i = 0; i < count; i++) {
            ws.spawnParticle(EnumParticleTypes.REDSTONE,
                    x + (rand.nextDouble() * 2.0D - 1.0D) * spreadX,
                    y + (rand.nextDouble() * 2.0D - 1.0D) * spreadY,
                    z + (rand.nextDouble() * 2.0D - 1.0D) * spreadZ,
                    0, r, g, b, 1.0D);
        }
    }

    /** Who fired this projectile (arrow, thrown item, fireball), or null. */
    public static Entity getProjectileOwner(Entity projectile) {
        if (projectile instanceof EntityArrow) {
            return ((EntityArrow) projectile).shootingEntity;
        }
        if (projectile instanceof EntityThrowable) {
            return ((EntityThrowable) projectile).getThrower();
        }
        if (projectile instanceof EntityFireball) {
            return ((EntityFireball) projectile).shootingEntity;
        }
        return null;
    }

    public static boolean isProjectile(Entity e) {
        return e instanceof net.minecraft.entity.IProjectile || e instanceof EntityFireball;
    }
}
