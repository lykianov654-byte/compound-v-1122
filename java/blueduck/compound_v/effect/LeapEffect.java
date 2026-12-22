package blueduck.compound_v.effect;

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

/** Hold the power key to crouch and charge, release to jump; landing from a height slams the ground. */
public class LeapEffect extends CompoundVEffect {
    private static final int MAX_CHARGE_TICKS = 25;
    private static final int MIN_CHARGE_TICKS = 3;
    private static final float SLAM_RADIUS = 4.0F;
    private static final float SLAM_MAX_DAMAGE = 8.0F;

    private enum State {IDLE, CHARGING, AIRBORNE}

    private static final Map<UUID, State> stateMap = new ConcurrentHashMap<UUID, State>();
    private static final Map<UUID, Integer> chargeTicks = new ConcurrentHashMap<UUID, Integer>();
    private static final Map<UUID, Long> lastHoldTick = new ConcurrentHashMap<UUID, Long>();
    private static final Map<UUID, Integer> airTicks = new ConcurrentHashMap<UUID, Integer>();

    public LeapEffect() {
        super("leap");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public boolean preventsFallDamage() {
        return true;
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return super.getStrengthMultiplier(amplifier) * 1.5D;
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.75D;
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        State state = stateMap.containsKey(uuid) ? stateMap.get(uuid) : State.IDLE;
        lastHoldTick.put(uuid, world.getTotalWorldTime());
        if (state == State.AIRBORNE) {
            return;
        }
        if (state == State.IDLE && !player.onGround) {
            return;
        }
        stateMap.put(uuid, State.CHARGING);
        int charge = Math.min((chargeTicks.containsKey(uuid) ? chargeTicks.get(uuid) : 0) + 1, MAX_CHARGE_TICKS);
        chargeTicks.put(uuid, charge);
        float chargePercent = (float) charge / MAX_CHARGE_TICKS;
        PowerUtil.message(player, "\u00a76\u00a7lLeap charge: " + (int) (chargePercent * 100.0F) + "%");
        if (charge % 5 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.CLOUD, player.posX, player.posY, player.posZ,
                    (int) (3.0F + chargePercent * 8.0F), 0.5D, 0.1D, 0.5D, 0.02D);
        }
        if (charge % 10 == 0) {
            PowerUtil.sound(world, player, SoundEvents.BLOCK_NOTE_BASEDRUM, 0.2F + chargePercent * 0.3F, 1.5F);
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
        State state = stateMap.containsKey(uuid) ? stateMap.get(uuid) : State.IDLE;

        if (state == State.CHARGING) {
            long lastHold = lastHoldTick.containsKey(uuid) ? lastHoldTick.get(uuid) : 0L;
            if (world.getTotalWorldTime() - lastHold >= 3L) {
                int charge = chargeTicks.containsKey(uuid) ? chargeTicks.get(uuid) : 0;
                if (charge >= MIN_CHARGE_TICKS) {
                    this.doLaunch(player, world, charge);
                } else {
                    stateMap.put(uuid, State.IDLE);
                    chargeTicks.remove(uuid);
                }
            }
        }
        if (state == State.AIRBORNE) {
            // The slam itself is triggered by the landing event (see onLand): by the time this tick runs,
            // the game has already reset fallDistance. Here we only give up if we never really left the ground.
            int air = (airTicks.containsKey(uuid) ? airTicks.get(uuid) : 0) + 1;
            airTicks.put(uuid, air);
            if (air > 400 || (air > 8 && player.onGround) || player.capabilities.isFlying || player.isInWater()) {
                this.resetState(uuid);
            }
        }
    }

    private void doLaunch(EntityPlayerMP player, WorldServer world, int charge) {
        float chargePercent = (float) charge / MAX_CHARGE_TICKS;
        Vec3d look = player.getLookVec();
        double horizontalPower = 1.0D + chargePercent * 3.0D;
        double verticalPower = 0.5D + chargePercent * 1.5D;
        player.motionX = look.x * horizontalPower;
        player.motionY = verticalPower;
        player.motionZ = look.z * horizontalPower;
        player.velocityChanged = true;
        stateMap.put(player.getUniqueID(), State.AIRBORNE);
        airTicks.put(player.getUniqueID(), 0);
        player.fallDistance = 0.0F;
        for (int i = 0; i < 16; i++) {
            double angle = (double) i / 16.0D * Math.PI * 2.0D;
            PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_NORMAL,
                    player.posX + Math.cos(angle) * 1.5D, player.posY, player.posZ + Math.sin(angle) * 1.5D,
                    1, 0.0D, 0.1D, 0.0D, 0.05D);
        }
        PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_LARGE, player.posX, player.posY, player.posZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        PowerUtil.sound(world, player, SoundEvents.ENTITY_FIREWORK_LAUNCH, 0.7F, 1.2F);
    }

    private static void doGroundSlam(EntityPlayerMP player, WorldServer world, float fallDist) {
        float damage = Math.min(SLAM_MAX_DAMAGE, fallDist * 1.5F);
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, SLAM_RADIUS)) {
            double dist = target.getDistance(player);
            float falloff = 1.0F - (float) (dist / SLAM_RADIUS) * 0.5F;
            CompoundVEffect.powerHurt(target, DamageSource.causePlayerDamage(player), damage * falloff);
            PowerUtil.knockAway(player, target, 1.2D, 0.4D);
        }
        PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_NORMAL, player.posX, player.posY, player.posZ, 20, 1.5D, 0.3D, 1.5D, 0.05D);
        PowerUtil.particles(world, EnumParticleTypes.CLOUD, player.posX, player.posY, player.posZ, 30, 2.0D, 0.1D, 2.0D, 0.1D);
        PowerUtil.sound(world, player, SoundEvents.ENTITY_GENERIC_BIG_FALL, 1.0F, 0.7F);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            this.resetState(entity.getUniqueID());
        }
    }

    private void resetState(UUID uuid) {
        stateMap.remove(uuid);
        chargeTicks.remove(uuid);
        lastHoldTick.remove(uuid);
        airTicks.remove(uuid);
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        this.resetState(entity.getUniqueID());
    }

    /** Called from the landing (fall) event: a leap that ends from a height slams the ground. */
    public static void onLand(EntityLivingBase entity, float distance) {
        if (!(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        UUID uuid = player.getUniqueID();
        State state = stateMap.get(uuid);
        if (state != State.AIRBORNE) {
            return;
        }
        if (distance > 3.0F) {
            doGroundSlam(player, player.getServerWorld(), distance);
        }
        stateMap.remove(uuid);
        chargeTicks.remove(uuid);
        lastHoldTick.remove(uuid);
        airTicks.remove(uuid);
    }
}
