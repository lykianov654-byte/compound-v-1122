package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hold the key while looking at someone to heal them; sneak + hold to heal yourself (out of combat). */
public class HealingEffect extends CompoundVEffect {
    private static final float PASSIVE_HEAL = 0.5F;
    private static final float TARGET_HEAL_PER_TICK = 0.5F;
    private static final double AURA_RANGE = 5.0D;
    private static final double TARGET_RANGE = 5.0D;
    private static final Map<UUID, Long> lastDamageTick = new ConcurrentHashMap<UUID, Long>();

    public HealingEffect() {
        super("healing");
    }

    public static void onPlayerDamaged(UUID playerUUID, long gameTime) {
        lastDamageTick.put(playerUUID, gameTime);
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.7D;
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        WorldServer world = player.getServerWorld();
        if (player.isSneaking()) {
            long now = world.getTotalWorldTime();
            long lastHit = lastDamageTick.containsKey(player.getUniqueID()) ? lastDamageTick.get(player.getUniqueID()) : 0L;
            boolean outOfCombat = now - lastHit >= Config.healingSelfDelayTicks;
            if (outOfCombat && player.getHealth() < player.getMaxHealth()) {
                player.heal((float) Config.healingSelfPerTick);
                PowerUtil.particles(world, EnumParticleTypes.HEART, player.posX, player.posY + player.height + 0.3D, player.posZ,
                        1, 0.3D, 0.2D, 0.3D, 0.0D);
                PowerUtil.particles(world, EnumParticleTypes.VILLAGER_HAPPY, player.posX, player.posY + player.height * 0.6D, player.posZ,
                        2, 0.3D, 0.4D, 0.3D, 0.0D);
            }
            return;
        }

        EntityLivingBase target = PowerUtil.getLookTarget(player, TARGET_RANGE);
        if (target == null || target.getHealth() >= target.getMaxHealth()) {
            return;
        }
        target.heal(TARGET_HEAL_PER_TICK);
        PowerUtil.particles(world, EnumParticleTypes.HEART, target.posX, target.posY + target.height + 0.3D, target.posZ,
                1, 0.3D, 0.2D, 0.3D, 0.0D);
        if (player.ticksExisted % 3 == 0) {
            Vec3d from = new Vec3d(player.posX, player.posY + player.height * 0.7D, player.posZ);
            Vec3d to = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
            PowerUtil.particleLine(world, EnumParticleTypes.VILLAGER_HAPPY, from, to, 0.5D);
        }
        if (player.ticksExisted % 20 == 0) {
            PowerUtil.sound(world, player, SoundEvents.BLOCK_NOTE_CHIME, 0.3F, 1.8F);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity)) {
            return;
        }
        if (entity.ticksExisted % 20 == 0 && entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(PASSIVE_HEAL);
        }
        // mobs with this power heal their allies around them
        if (!(entity instanceof EntityPlayerMP) && entity.ticksExisted % 20 == 0) {
            boolean healerHostile = entity instanceof IMob;
            for (EntityLivingBase target : PowerUtil.getLivingAround(entity, AURA_RANGE)) {
                boolean targetHostile = target instanceof IMob;
                if (healerHostile == targetHostile && target.getHealth() < target.getMaxHealth()) {
                    target.heal(PASSIVE_HEAL);
                    PowerUtil.particles(entity.world, EnumParticleTypes.HEART, target.posX, target.posY + target.height + 0.3D,
                            target.posZ, 2, 0.3D, 0.2D, 0.3D, 0.0D);
                }
            }
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }
}
