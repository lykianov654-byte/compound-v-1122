package blueduck.compound_v.effect;

import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hold the key while looking at a target: after a few seconds its head pops. Higher levels are faster. */
public class HeadPopEffect extends CompoundVEffect {
    private static final double RANGE = 32.0D;
    private static final int TICKS_TO_POP = 80;
    private static final float POP_DAMAGE = 40.0F;
    private static final Map<UUID, FocusData> focusMap = new ConcurrentHashMap<UUID, FocusData>();

    public HeadPopEffect() {
        super("head_pop");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void holdActivate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        WorldServer world = player.getServerWorld();
        EntityLivingBase target = PowerUtil.getLookTarget(player, RANGE);
        if (target == null) {
            if (focusMap.containsKey(uuid)) {
                this.resetFocus(uuid, world);
            }
            return;
        }
        FocusData focus = focusMap.get(uuid);
        if (focus == null || focus.targetId != target.getEntityId()) {
            if (focus != null) {
                this.resetFocus(uuid, world);
            }
            focus = new FocusData(target.getEntityId());
            focusMap.put(uuid, focus);
        }
        focus.ticksFocused++;
        float progress = Math.min(1.0F, (float) focus.ticksFocused / (float) (TICKS_TO_POP - amplifier * 15));
        double headY = target.posY + target.height - 0.2D;
        double headX = target.posX;
        double headZ = target.posZ;
        double spread = 0.12D + progress * 0.08D;
        PowerUtil.dust(world, headX, headY, headZ, 0.5F, 0.0F, 0.0F, 1 + (int) (progress * 6.0F), spread, spread, spread);
        if (progress > 0.3F) {
            PowerUtil.dust(world, headX, headY, headZ, 0.9F, 0.1F, 0.05F, (int) ((progress - 0.3F) / 0.7F * 8.0F), spread * 0.7D, spread * 0.7D, spread * 0.7D);
        }
        if (progress > 0.6F && focus.ticksFocused % 2 == 0) {
            PowerUtil.dust(world, headX, headY + 0.1D, headZ, 0.7F, 0.05F, 0.02F, 2, 0.2D, 0.15D, 0.2D);
        }
        if (progress > 0.75F && focus.ticksFocused % 4 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.DRIP_LAVA, headX, headY, headZ, 1, 0.1D, 0.0D, 0.1D, 0.0D);
        }
        if (focus.ticksFocused % 20 == 0) {
            PowerUtil.sound(world, headX, target.posY, headZ, SoundEvents.BLOCK_NOTE_BASEDRUM, 0.15F + progress * 0.5F, 0.5F + progress * 0.6F);
        }
        if (progress > 0.4F && focus.ticksFocused % 15 == 0) {
            PowerUtil.sound(world, headX, target.posY, headZ, SoundEvents.ENTITY_SLIME_SQUISH, 0.2F + progress * 0.4F, 0.8F);
        }
        if (focus.ticksFocused >= TICKS_TO_POP - amplifier * 10) {
            this.popHead(player, target, world);
            focusMap.remove(uuid);
        }
    }

    private void popHead(EntityPlayerMP player, EntityLivingBase target, WorldServer world) {
        double headX = target.posX;
        double headY = target.posY + target.height;
        double headZ = target.posZ;
        target.hurtResistantTime = 0;
        target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), POP_DAMAGE);
        boolean killed = !target.isEntityAlive();
        spawnHeadPopBurst(world, headX, headY, headZ, target.posY, killed, player.getRNG());
    }

    public static void spawnHeadPopBurst(World world, double headX, double headY, double headZ, double feetY, boolean killed, Random random) {
        PowerUtil.dust(world, headX, headY, headZ, 0.9F, 0.1F, 0.05F, 40, 0.3D, 0.3D, 0.3D);
        PowerUtil.dust(world, headX, headY, headZ, 0.5F, 0.0F, 0.0F, 50, 0.8D, 0.6D, 0.8D);
        PowerUtil.dust(world, headX, headY - 0.3D, headZ, 0.7F, 0.05F, 0.02F, 30, 1.0D, 0.8D, 1.0D);
        PowerUtil.particles(world, EnumParticleTypes.DAMAGE_INDICATOR, headX, headY, headZ, 25, 0.5D, 0.4D, 0.5D, 0.15D);
        for (int i = 0; i < 12; i++) {
            double angle = (Math.PI * 2.0D) * i / 12.0D;
            for (double r = 0.5D; r < 2.5D; r += 0.6D) {
                PowerUtil.dust(world, headX + Math.cos(angle) * r, headY - r * 0.3D, headZ + Math.sin(angle) * r,
                        0.5F, 0.0F, 0.0F, 2, 0.1D, 0.15D, 0.1D);
            }
        }
        for (int i = 0; i < 8; i++) {
            double ox = (random.nextDouble() - 0.5D) * 1.5D;
            double oz = (random.nextDouble() - 0.5D) * 1.5D;
            PowerUtil.particles(world, EnumParticleTypes.DRIP_LAVA, headX + ox, headY + 0.2D, headZ + oz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (killed) {
            PowerUtil.dust(world, headX, headY, headZ, 0.9F, 0.1F, 0.05F, 30, 1.5D, 1.2D, 1.5D);
            PowerUtil.dust(world, headX, headY - 0.5D, headZ, 0.5F, 0.0F, 0.0F, 40, 2.0D, 1.5D, 2.0D);
        }
        PowerUtil.sound(world, headX, feetY, headZ, SoundEvents.ENTITY_SLIME_SQUISH, 0.7F, 1.8F);
        PowerUtil.sound(world, headX, feetY, headZ, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2F, 0.4F);
    }

    private void resetFocus(UUID uuid, WorldServer world) {
        FocusData focus = focusMap.remove(uuid);
        if (focus != null) {
            Entity target = world.getEntityByID(focus.targetId);
            if (target != null) {
                PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, target.posX, target.posY + target.height, target.posZ,
                        5, 0.2D, 0.2D, 0.2D, 0.02D);
            }
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            focusMap.remove(entity.getUniqueID());
        }
    }

    private static class FocusData {
        final int targetId;
        int ticksFocused;

        FocusData(int targetId) {
            this.targetId = targetId;
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        focusMap.remove(entity.getUniqueID());
    }
}
