package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.item.AntiVItem;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Soldier Boy's chest blast: press the key to charge, then a beam sweeps out of your chest.
 * Sneak + key (if enabled) charges a nova instead. The beam strips powers from whoever it hits.
 * The beam is drawn with coloured particles (the original used a custom renderer).
 */
public class ChestBlastEffect extends CompoundVEffect {
    private static final String COLOR_TAG = "compound_v_chestblast_color";
    private static final double BEAM_TURN_DEG = 5.0D;
    private static final double BEAM_WIDTH = 0.8D;
    private static final Map<UUID, PlayerBlastState> stateMap = new ConcurrentHashMap<UUID, PlayerBlastState>();

    private enum BlastState {IDLE, CHARGING, BLASTING, NOVA_CHARGING}

    private static class PlayerBlastState {
        BlastState state = BlastState.IDLE;
        int ticksRemaining;
        long cooldownEndTime;
        Vec3d beamDirection;
        final Set<UUID> strippedThisBlast = new HashSet<UUID>();
    }

    public ChestBlastEffect() {
        super("chest_blast");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return super.getStrengthMultiplier(amplifier) * 2.0D;
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return super.getDamageReduction(amplifier) * 0.5D;
    }

    @Override
    public double getKnockbackReduction(int amplifier) {
        return super.getKnockbackReduction(amplifier) * 0.3D;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    public static boolean isBlasting(UUID uuid) {
        PlayerBlastState s = stateMap.get(uuid);
        return s != null && s.state == BlastState.BLASTING;
    }

    public static boolean isCharging(UUID uuid) {
        PlayerBlastState s = stateMap.get(uuid);
        return s != null && s.state == BlastState.CHARGING;
    }

    // ---------------------------------------------------------------- colour of the beam (per player, rolled once)

    private static int getBeamColor(EntityPlayerMP player) {
        if (player.getEntityData().hasKey(COLOR_TAG)) {
            return player.getEntityData().getInteger(COLOR_TAG);
        }
        java.util.Random rng = player.getRNG();
        int rolled;
        if (rng.nextInt(250) == 0) {
            rolled = 7;      // rainbow
        } else if (rng.nextInt(200) == 0) {
            rolled = 8;      // black
        } else if (rng.nextInt(200) == 0) {
            rolled = 2;      // red
        } else if (rng.nextInt(80) == 0) {
            rolled = 3;      // green
        } else {
            rolled = 6;      // golden
        }
        player.getEntityData().setInteger(COLOR_TAG, rolled);
        return rolled;
    }

    private static float[] beamRgb(int color, long time, boolean core) {
        switch (color) {
            case 2:
                return core ? new float[] {1.0F, 0.25F, 0.2F} : new float[] {0.8F, 0.08F, 0.05F};
            case 3:
                return core ? new float[] {0.4F, 1.0F, 0.3F} : new float[] {0.15F, 0.8F, 0.1F};
            case 7: {
                float hue = (float) (time % 70L) / 70.0F;
                int rgb = java.awt.Color.HSBtoRGB(hue, 1.0F, core ? 1.0F : 0.85F);
                return new float[] {((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F};
            }
            case 8:
                return core ? new float[] {0.12F, 0.05F, 0.18F} : new float[] {0.04F, 0.0F, 0.08F};
            default:
                return core ? new float[] {1.0F, 0.85F, 0.2F} : new float[] {1.0F, 0.5F, 0.1F};
        }
    }

    private static void dustAt(EntityPlayerMP player, WorldServer world, double x, double y, double z, int count,
                               double sx, double sy, double sz, boolean core) {
        float[] c = beamRgb(getBeamColor(player), world.getTotalWorldTime(), core);
        PowerUtil.dust(world, x, y, z, c[0], c[1], c[2], count, sx, sy, sz);
    }

    // ---------------------------------------------------------------- activation

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        PlayerBlastState state = stateMap.get(uuid);
        if (state == null) {
            state = new PlayerBlastState();
            stateMap.put(uuid, state);
        }
        WorldServer world = player.getServerWorld();
        long now = world.getTotalWorldTime();
        if (state.state != BlastState.IDLE) {
            return;
        }
        if (now < state.cooldownEndTime) {
            PowerUtil.message(player, "\u00a77Chest Blast cooldown: " + ((state.cooldownEndTime - now) / 20L) + "s");
            return;
        }
        if (player.isSneaking() && Config.chestBlastNovaEnabled) {
            state.state = BlastState.NOVA_CHARGING;
            state.ticksRemaining = Config.chestBlastNovaChargeTime;
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 2.0F, 0.3F);
        } else {
            state.state = BlastState.CHARGING;
            state.ticksRemaining = Config.chestBlastChargeTime;
            PowerUtil.sound(world, player, SoundEvents.ENTITY_GENERIC_BIG_FALL, 1.5F, 0.5F);
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 1.0F, 0.6F);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (this.isSuppressedFor(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        PlayerBlastState state = stateMap.get(player.getUniqueID());
        if (state == null || state.state == BlastState.IDLE) {
            return;
        }
        WorldServer world = player.getServerWorld();
        state.ticksRemaining--;
        if (state.state == BlastState.CHARGING) {
            this.tickCharging(player, world, state);
        } else if (state.state == BlastState.BLASTING) {
            this.tickBlasting(player, world, state);
        } else if (state.state == BlastState.NOVA_CHARGING) {
            this.tickNovaCharging(player, world, state);
        }
    }

    // ---------------------------------------------------------------- charging

    private void tickCharging(EntityPlayerMP player, WorldServer world, PlayerBlastState state) {
        int elapsed = Config.chestBlastChargeTime - state.ticksRemaining;
        float chargePercent = (float) elapsed / Config.chestBlastChargeTime;
        PowerUtil.message(player, "\u00a76\u00a7lChest Blast charging: " + (state.ticksRemaining / 20) + "s");
        double chestY = player.posY + player.height * 0.6D;
        if (player.ticksExisted % 2 == 0) {
            int count = (int) (2.0F + chargePercent * 10.0F);
            for (int i = 0; i < count; i++) {
                double angle = (player.ticksExisted * 0.3D + i * (Math.PI * 2.0D / count)) % (Math.PI * 2.0D);
                double radius = 1.5D * (1.0D - chargePercent * 0.6D);
                PowerUtil.dust(world, player.posX + Math.cos(angle) * radius, chestY, player.posZ + Math.sin(angle) * radius,
                        1.0F, 0.7F, 0.1F, 1, 0.05D, 0.05D, 0.05D);
            }
        }
        if (player.ticksExisted % 4 == 0) {
            dustAt(player, world, player.posX, chestY, player.posZ, 1 + (int) (chargePercent * 4.0F), 2.0D, 0.5D, 2.0D, false);
        }
        if (chargePercent > 0.5F && player.ticksExisted % 6 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, player.posX, chestY, player.posZ, 3, 0.8D, 0.3D, 0.8D, 0.1D);
        }
        if (player.ticksExisted % 20 == 0) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 0.5F + chargePercent, 0.5F + chargePercent * 0.6F);
        }
        if (state.ticksRemaining <= 0) {
            state.state = BlastState.BLASTING;
            state.ticksRemaining = Config.chestBlastDuration;
            state.strippedThisBlast.clear();
            state.beamDirection = null;
            for (EntityLivingBase target : PowerUtil.getLivingAround(player, 8.0D)) {
                double dist = target.getDistance(player);
                float burstDamage = (float) (Config.chestBlastBurstDamage * (1.0D - dist / 8.0D));
                CompoundVEffect.powerHurt(target, DamageSource.causeIndirectMagicDamage(player, player), burstDamage);
                PowerUtil.knockAway(player, target, 2.0D * (1.0D - dist / 8.0D), 0.5D);
            }
            world.newExplosion(player, player.posX, chestY, player.posZ, 0.0F, false, false);
            PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_HUGE, player.posX, chestY, player.posZ, 3, 0.0D, 0.0D, 0.0D, 0.0D);
            for (int i = 0; i < 24; i++) {
                double angle = (double) i / 24.0D * Math.PI * 2.0D;
                dustAt(player, world, player.posX + Math.cos(angle) * 3.0D, chestY, player.posZ + Math.sin(angle) * 3.0D, 1, 0.1D, 0.1D, 0.1D, true);
            }
            PowerUtil.sound(world, player, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.3F);
            PowerUtil.sound(world, player, SoundEvents.ENTITY_LIGHTNING_THUNDER, 1.5F, 0.4F);
        }
    }

    // ---------------------------------------------------------------- the beam

    private void tickBlasting(EntityPlayerMP player, WorldServer world, PlayerBlastState state) {
        PowerUtil.message(player, "\u00a7c\u00a7lChest Blast active: " + (state.ticksRemaining / 20) + "s");
        player.motionX = 0.0D;
        player.motionZ = 0.0D;
        if (player.onGround) {
            player.motionY = 0.0D;
        }
        player.velocityChanged = true;
        player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 5, 255, false, false));

        Vec3d desired = player.getLookVec();
        Vec3d chest = new Vec3d(player.posX, player.posY + player.height * 0.6D, player.posZ);
        double blastRange = Config.chestBlastRange;
        if (state.beamDirection == null) {
            state.beamDirection = desired;
        }
        double angleBetween = Math.acos(Math.max(-1.0D, Math.min(1.0D, state.beamDirection.dotProduct(desired))));
        double maxAngle = Math.toRadians(BEAM_TURN_DEG);
        Vec3d lookDir;
        if (angleBetween <= maxAngle || angleBetween < 0.001D) {
            lookDir = desired;
        } else {
            double t = maxAngle / angleBetween;
            lookDir = new Vec3d(
                    state.beamDirection.x + (desired.x - state.beamDirection.x) * t,
                    state.beamDirection.y + (desired.y - state.beamDirection.y) * t,
                    state.beamDirection.z + (desired.z - state.beamDirection.z) * t).normalize();
        }
        state.beamDirection = lookDir;

        Vec3d beamEnd = chest.add(lookDir.scale(blastRange));
        double effectiveRange = blastRange;
        Vec3d hitPos = beamEnd;
        if (Config.chestBlastBlockedByWalls) {
            RayTraceResult hit = world.rayTraceBlocks(chest, beamEnd, false, true, false);
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                hitPos = hit.hitVec;
                effectiveRange = chest.distanceTo(hitPos);
            }
        }

        // beam visual: a line of coloured dust (every other tick to spare the network)
        if (player.ticksExisted % 2 == 0) {
            int steps = (int) (effectiveRange / 1.2D);
            for (int i = 1; i <= steps; i++) {
                Vec3d p = chest.add(lookDir.scale(i * 1.2D));
                dustAt(player, world, p.x, p.y, p.z, 1, 0.12D, 0.12D, 0.12D, i % 2 == 0);
            }
        }
        dustAt(player, world, player.posX, chest.y, player.posZ, 3, 0.2D, 0.15D, 0.2D, true);
        if (player.ticksExisted % 4 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_NORMAL, hitPos.x, hitPos.y, hitPos.z, 1, 1.0D, 1.0D, 1.0D, 0.0D);
        }

        double blockBreakChance = Config.chestBlastBlockBreakChance;
        if (blockBreakChance > 0.0D) {
            double step = 0.8D;
            int steps = (int) (blastRange / step);
            for (int i = 2; i <= steps; i++) {
                if (i * step > effectiveRange + 1.0D) {
                    break;
                }
                Vec3d point = chest.add(lookDir.scale(i * step));
                BlockPos core = new BlockPos(point.x, point.y, point.z);
                tryBreakBlock(world, core, player, 0.95D);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx != 0 || dy != 0 || dz != 0) {
                                int manhattan = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                                double chance = manhattan <= 1 ? blockBreakChance : blockBreakChance * 0.3D;
                                tryBreakBlock(world, core.add(dx, dy, dz), player, chance);
                            }
                        }
                    }
                }
            }
        }

        for (EntityLivingBase target : PowerUtil.getLivingAround(player, effectiveRange)) {
            Vec3d toTarget = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ).subtract(chest);
            double dist = toTarget.lengthVector();
            if (dist > effectiveRange || dist < 0.5D) {
                continue;
            }
            double dot = toTarget.normalize().dotProduct(lookDir);
            double minDot = 1.0D - Math.min(BEAM_WIDTH / dist, 0.25D);
            if (dot < minDot) {
                continue;
            }
            boolean alreadyStripped = state.strippedThisBlast.contains(target.getUniqueID());
            if (!alreadyStripped || target.hurtResistantTime <= 0) {
                target.hurtResistantTime = 0;
                float dmg = (float) Config.chestBlastBeamDamage;
                if (target instanceof EntityPlayer) {
                    dmg *= 0.5F;
                }
                CompoundVEffect.powerHurt(target, DamageSource.causeIndirectMagicDamage(player, player), dmg);
            }
            if (!alreadyStripped && Config.chestBlastStripsPowers) {
                boolean canStrip = !target.isPotionActive(ModPotions.INVINCIBLE) || Config.chestBlastStripsInvincible;
                if (Config.chestBlastShieldBlocksStrip && target.isActiveItemStackBlocking()) {
                    canStrip = false;
                }
                if (CompoundVEffect.hasAnyPower(target)) {
                    state.strippedThisBlast.add(target.getUniqueID());
                    if (canStrip) {
                        AntiVItem.stripCompoundVEffects(target);
                        PowerUtil.knockAway(player, target, 2.5D, 0.6D);
                        target.hurtResistantTime = 40;
                        PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_LARGE, target.posX, target.posY + target.height * 0.5D, target.posZ,
                                2, 0.0D, 0.0D, 0.0D, 0.0D);
                        PowerUtil.sound(world, target, SoundEvents.BLOCK_BREWING_STAND_BREW, 1.0F, 0.5F);
                    } else {
                        PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, target.posX, target.posY + target.height * 0.5D, target.posZ,
                                15, 0.3D, 0.4D, 0.3D, 0.1D);
                    }
                }
            }
            if (player.ticksExisted % 5 == 0) {
                dustAt(player, world, target.posX, target.posY + target.height * 0.5D, target.posZ, 5, 0.3D, 0.3D, 0.3D, false);
            }
        }
        if (player.ticksExisted % 3 == 0) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_BLAZE_SHOOT, 1.0F, 0.3F);
        }
        if (player.ticksExisted % 10 == 0) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_BLAZE_SHOOT, 1.5F, 0.4F);
        }
        if (state.ticksRemaining <= 0) {
            state.state = BlastState.IDLE;
            state.cooldownEndTime = world.getTotalWorldTime() + Config.chestBlastCooldown;
            PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_NORMAL, player.posX, chest.y, player.posZ, 20, 0.5D, 0.3D, 0.5D, 0.05D);
        }
    }

    private static void tryBreakBlock(WorldServer world, BlockPos pos, EntityPlayerMP player, double chance) {
        if (chance < 1.0D && player.getRNG().nextDouble() >= chance) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock().isAir(state, world, pos)) {
            return;
        }
        float hardness = state.getBlockHardness(world, pos);
        if (hardness < 0.0F || hardness >= 50.0F) {
            return;
        }
        world.destroyBlock(pos, Config.chestBlastBlockBreakDrops);
    }

    // ---------------------------------------------------------------- nova

    private void tickNovaCharging(EntityPlayerMP player, WorldServer world, PlayerBlastState state) {
        float chargePercent = 1.0F - (float) state.ticksRemaining / Config.chestBlastNovaChargeTime;
        PowerUtil.message(player, "\u00a7c\u00a7lNova charging: " + Math.max(0, state.ticksRemaining / 20) + "s");
        double radius = Config.chestBlastNovaRadius;
        double chestY = player.posY + player.height * 0.6D;
        if (player.ticksExisted % 2 == 0) {
            int count = (int) (3.0F + chargePercent * 14.0F);
            for (int i = 0; i < count; i++) {
                double angle = (player.ticksExisted * 0.3D + i * (Math.PI * 2.0D / count)) % (Math.PI * 2.0D);
                double r = radius * 0.6D * (1.0D - chargePercent * 0.6D);
                PowerUtil.dust(world, player.posX + Math.cos(angle) * r, chestY, player.posZ + Math.sin(angle) * r,
                        1.0F, 0.7F, 0.1F, 1, 0.05D, 0.05D, 0.05D);
            }
        }
        if (player.ticksExisted % 4 == 0) {
            dustAt(player, world, player.posX, chestY, player.posZ, 2 + (int) (chargePercent * 5.0F), radius * 0.5D, 0.6D, radius * 0.5D, false);
        }
        if (state.ticksRemaining % 20 == 0) {
            PowerUtil.sound(world, player, SoundEvents.ENTITY_CREEPER_PRIMED, 0.5F + chargePercent, 0.3F + chargePercent * 0.5F);
        }
        if (state.ticksRemaining <= 0) {
            this.detonateNova(player, world, state);
        }
    }

    private void detonateNova(EntityPlayerMP player, WorldServer world, PlayerBlastState state) {
        double cx = player.posX;
        double cy = player.posY + player.height * 0.5D;
        double cz = player.posZ;
        double radius = Config.chestBlastNovaRadius;
        float novaDamage = (float) Config.chestBlastNovaDamage;
        double knockback = Config.chestBlastNovaKnockback;
        float blockPower = Config.chestBlastNovaBreaksBlocks ? (float) Config.chestBlastNovaPower : 0.0F;
        world.newExplosion(player, cx, cy, cz, blockPower, false, Config.chestBlastNovaBreaksBlocks);
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, radius)) {
            double dist = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ).distanceTo(new Vec3d(cx, cy, cz));
            if (dist > radius) {
                continue;
            }
            float falloff = (float) (1.0D - dist / radius);
            float dmg = novaDamage * falloff;
            if (dmg <= 0.0F) {
                continue;
            }
            target.hurtResistantTime = 0;
            CompoundVEffect.powerHurt(target, DamageSource.causeIndirectMagicDamage(player, player), dmg);
            PowerUtil.knockAway(player, target, knockback * falloff, 0.4D * falloff + 0.2D);
        }
        for (int i = 0; i < 36; i++) {
            double angle = (double) i / 36.0D * Math.PI * 2.0D;
            dustAt(player, world, cx + Math.cos(angle) * radius * 0.5D, cy, cz + Math.sin(angle) * radius * 0.5D, 2, 0.2D, 0.3D, 0.2D, true);
        }
        PowerUtil.particles(world, EnumParticleTypes.EXPLOSION_HUGE, cx, cy, cz, 3, 1.0D, 0.5D, 1.0D, 0.0D);
        state.state = BlastState.IDLE;
        state.cooldownEndTime = world.getTotalWorldTime() + Config.chestBlastCooldown;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            stateMap.remove(entity.getUniqueID());
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        PlayerBlastState state = stateMap.get(entity.getUniqueID());
        if (state != null && state.state != BlastState.IDLE) {
            state.state = BlastState.IDLE;
            state.ticksRemaining = 0;
            state.strippedThisBlast.clear();
        }
    }
}
