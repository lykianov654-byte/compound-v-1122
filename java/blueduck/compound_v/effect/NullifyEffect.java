package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Toggleable field that switches off the powers of everyone inside it (except other Nullify holders). */
public class NullifyEffect extends CompoundVEffect {
    private static final int EFFECT_REFRESH_DURATION = 3;
    private static final Map<UUID, Boolean> activeState = new ConcurrentHashMap<UUID, Boolean>();

    public NullifyEffect() {
        super("nullify");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    public static boolean isActive(UUID uuid) {
        Boolean b = activeState.get(uuid);
        return b != null && b;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        boolean nowActive = !isActive(uuid);
        activeState.put(uuid, nowActive);
        if (nowActive) {
            PowerUtil.message(player, "\u00a78\u00a7lNullification Field: ACTIVE");
            PowerUtil.sound(player.world, player, SoundEvents.BLOCK_PORTAL_TRIGGER, 1.0F, 0.5F);
        } else {
            PowerUtil.message(player, "\u00a77Nullification Field: OFF");
            PowerUtil.sound(player.world, player, SoundEvents.BLOCK_PORTAL_TRAVEL, 0.4F, 0.5F);
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (!(entity instanceof EntityPlayerMP) || !isActive(entity.getUniqueID())) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        double radius = Config.nullifyRadius;
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, radius)) {
            if (!target.isPotionActive(ModPotions.NULLIFY)) {
                target.addPotionEffect(new PotionEffect(ModPotions.NULLIFIED, EFFECT_REFRESH_DURATION, 0, false, true));
            }
        }
        if (player.ticksExisted % 8 == 0) {
            int points = 16;
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D) * i / points + player.ticksExisted * 0.01D;
                double rr = radius * (0.85D + player.getRNG().nextDouble() * 0.15D);
                PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX + Math.cos(angle) * rr,
                        player.posY + 0.2D + player.getRNG().nextDouble() * 1.5D, player.posZ + Math.sin(angle) * rr,
                        1, 0.05D, 0.1D, 0.05D, 0.0D);
            }
        }
        if (player.ticksExisted % 4 == 0) {
            PowerUtil.particles(world, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ,
                    2, radius * 0.4D, 0.8D, radius * 0.4D, 0.0D);
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            activeState.remove(entity.getUniqueID());
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        activeState.remove(entity.getUniqueID());
    }
}
