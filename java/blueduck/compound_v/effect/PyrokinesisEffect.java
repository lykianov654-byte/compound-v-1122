package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Immune to fire. Hold the key to charge and release a fireball (taps fire small ones), sneak + key
 * releases a flame wave around you. Fireballs are limited by stored charges that regenerate.
 */
public class PyrokinesisEffect extends CompoundVEffect {
    private static final Map<UUID, PyroState> stateMap = new ConcurrentHashMap<UUID, PyroState>();

    public PyrokinesisEffect() {
        super("pyrokinesis");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    private static PyroState state(UUID uuid) {
        PyroState s = stateMap.get(uuid);
        if (s == null) {
            s = new PyroState();
            s.charges = Config.pyroMaxCharges;
            stateMap.put(uuid, s);
        }
        return s;
    }

    public static boolean hasFireImmunity(EntityLivingBase entity) {
        return entity.isPotionActive(ModPotions.PYROKINESIS) && !arePowersSuppressed(entity);
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        if (arePowersSuppressed(player) || !player.isSneaking()) {
            return;
        }
        PyroState s = state(player.getUniqueID());
        long now = player.getServerWorld().getTotalWorldTime();
        if (now >= s.flameWaveCooldownEnd) {
            s.flameWaveCooldownEnd = now + Config.pyroFlameWaveCooldown;
            this.flameWave(player, player.getServerWorld());
        } else {
            PowerUtil.msg(player, "msg.compound_v.flame_wave_cooldown", (s.flameWaveCooldownEnd - now + 19L) / 20L);
        }
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        if (!arePowersSuppressed(player) && !player.isSneaking()) {
            state(player.getUniqueID()).heldThisTick = true;
        }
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
        PyroState s = state(player.getUniqueID());
        if (player.isBurning()) {
            player.extinguish();
        }
        if (s.charges < Config.pyroMaxCharges) {
            s.regenCounter++;
            if (s.regenCounter >= Config.pyroChargeRegenTicks) {
                s.regenCounter = 0;
                s.charges = Math.min(Config.pyroMaxCharges, s.charges + 1);
            }
        }
        boolean held = s.heldThisTick;
        s.heldThisTick = false;
        if (held) {
            long left = s.flameWaveCooldownEnd - world.getTotalWorldTime();
            ITextComponent line = new TextComponentTranslation("msg.compound_v.fireballs", s.charges, Config.pyroMaxCharges);
            if (s.charges < Config.pyroMaxCharges) {
                line.appendText(" ").appendSibling(new TextComponentTranslation("msg.compound_v.fireballs_regen", (Config.pyroChargeRegenTicks - s.regenCounter + 19) / 20));
            }
            if (left > 0L) {
                line.appendText(" ").appendSibling(new TextComponentTranslation("msg.compound_v.flame_wave_left", (left + 19L) / 20L));
            }
            player.sendStatusMessage(line, true);
        }

        if (!Config.pyroChargeEnabled) {
            if (held) {
                if (!s.charging) {
                    s.charging = true;
                    s.chargeTicks = 0;
                    this.fireChargedFireball(player, world, s);
                }
            } else {
                s.charging = false;
            }
            return;
        }
        if (held) {
            if (!s.charging) {
                s.charging = true;
                s.chargeTicks = 0;
            } else {
                s.chargeTicks = Math.min(Config.pyroMaxChargeTime, s.chargeTicks + 1);
            }
            Vec3d look = player.getLookVec();
            Vec3d right = new Vec3d(-look.z, 0.0D, look.x).normalize();
            Vec3d eye = player.getPositionEyes(1.0F);
            double hx = eye.x + look.x * 1.1D + right.x * 0.35D;
            double hy = eye.y + look.y * 1.1D - 0.35D;
            double hz = eye.z + look.z * 1.1D + right.z * 0.35D;
            int count = 1 + (int) (2.0F * ((float) s.chargeTicks / Config.pyroMaxChargeTime));
            PowerUtil.particles(world, EnumParticleTypes.FLAME, hx, hy, hz, count, 0.06D, 0.06D, 0.06D, 0.005D);
            if (s.chargeTicks == Config.pyroMaxChargeTime) {
                PowerUtil.sound(world, player, SoundEvents.ITEM_FIRECHARGE_USE, 0.6F, 0.7F);
            }
        } else if (s.charging) {
            s.charging = false;
            this.fireChargedFireball(player, world, s);
            s.chargeTicks = 0;
        }
    }

    private void fireChargedFireball(EntityPlayerMP player, WorldServer world, PyroState s) {
        if (s.charges <= 0) {
            PowerUtil.sound(world, player, SoundEvents.BLOCK_NOTE_BASS, 0.4F, 1.4F);
            return;
        }
        s.charges--;
        float chargeFrac = Config.pyroMaxChargeTime <= 0 ? 0.0F : (float) s.chargeTicks / Config.pyroMaxChargeTime;
        chargeFrac = Math.max(0.0F, Math.min(1.0F, chargeFrac));
        double speed = lerp(Config.pyroMinSpeed, Config.pyroMaxSpeed, chargeFrac);
        float explosion = (float) lerp(Config.pyroMinExplosion, Config.pyroMaxExplosion, chargeFrac);
        Vec3d look = player.getLookVec();
        Vec3d eye = player.getPositionEyes(1.0F);
        double sx = eye.x + look.x;
        double sy = eye.y + look.y;
        double sz = eye.z + look.z;
        if (chargeFrac < 0.4F) {
            EntitySmallFireball fb = new EntitySmallFireball(world, player, look.x, look.y, look.z);
            fb.setPosition(sx, sy, sz);
            fb.motionX = look.x * speed;
            fb.motionY = look.y * speed;
            fb.motionZ = look.z * speed;
            world.spawnEntity(fb);
        } else {
            EntityLargeFireball fb = new EntityLargeFireball(world, player, look.x, look.y, look.z);
            fb.explosionPower = Math.max(1, Math.round(explosion));
            fb.setPosition(sx, sy, sz);
            fb.motionX = look.x * speed;
            fb.motionY = look.y * speed;
            fb.motionZ = look.z * speed;
            world.spawnEntity(fb);
        }
        PowerUtil.particles(world, EnumParticleTypes.FLAME, sx, sy, sz, 12, 0.1D, 0.1D, 0.1D, 0.05D);
        PowerUtil.sound(world, player, SoundEvents.ENTITY_BLAZE_SHOOT, 1.0F, 0.8F + chargeFrac * 0.4F);
    }

    private void flameWave(EntityPlayerMP player, WorldServer world) {
        double radius = Config.pyroFlameWaveRadius;
        float peak = (float) Config.pyroFlameWaveDamage;
        int ringPoints = 28;
        for (int i = 0; i < ringPoints; i++) {
            double ang = (Math.PI * 2.0D) * i / ringPoints;
            double rr = radius * (0.5D + player.getRNG().nextDouble() * 0.5D);
            PowerUtil.particles(world, EnumParticleTypes.FLAME, player.posX + Math.cos(ang) * rr, player.posY + 0.3D,
                    player.posZ + Math.sin(ang) * rr, 1, 0.05D, 0.15D, 0.05D, 0.02D);
        }
        PowerUtil.particles(world, EnumParticleTypes.SMOKE_LARGE, player.posX, player.posY + 0.2D, player.posZ, 8, radius * 0.35D, 0.1D, radius * 0.35D, 0.0D);
        PowerUtil.sound(world, player, SoundEvents.ITEM_FIRECHARGE_USE, 2.0F, 0.6F);
        PowerUtil.sound(world, player, SoundEvents.ENTITY_BLAZE_SHOOT, 1.4F, 0.5F);
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, radius)) {
            double dist = target.getDistance(player);
            float falloff = (float) (1.0D - dist / (radius + 0.5D));
            target.setFire(Config.pyroFlameWaveFireSeconds);
            if (peak > 0.0F) {
                CompoundVEffect.powerHurt(target, DamageSource.causePlayerDamage(player), peak * falloff);
            }
            PowerUtil.knockAway(player, target, 0.8D * falloff, 0.35D * falloff);
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        PyroState s = stateMap.get(entity.getUniqueID());
        if (s != null) {
            s.charging = false;
            s.chargeTicks = 0;
            s.heldThisTick = false;
        }
    }

    private static double lerp(double a, double b, float t) {
        return a + (b - a) * t;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            stateMap.remove(entity.getUniqueID());
        }
    }

    private static class PyroState {
        int charges;
        int regenCounter;
        boolean charging;
        int chargeTicks;
        boolean heldThisTick;
        long flameWaveCooldownEnd;
    }
}
