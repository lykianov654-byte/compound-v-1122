package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** After 12 seconds without damage the holder regenerates 1 HP every half second. */
public class EnhancedRegenEffect extends CompoundVEffect {
    private static final int NO_DAMAGE_TICKS = 240;
    private static final float HEAL_PER_TICK = 1.0F;
    private static final Map<UUID, Long> lastDamageTick = new ConcurrentHashMap<UUID, Long>();
    private static final Set<UUID> wasHealing = ConcurrentHashMap.newKeySet();

    public EnhancedRegenEffect() {
        super("enhanced_regen");
    }

    public static void onPlayerDamaged(UUID playerUUID, long gameTime) {
        lastDamageTick.put(playerUUID, gameTime);
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        WorldServer world = player.getServerWorld();
        UUID uuid = player.getUniqueID();
        long now = world.getTotalWorldTime();
        Long lastHit = lastDamageTick.get(uuid);
        long ticksSinceDamage = now - (lastHit == null ? 0L : lastHit);
        boolean healthFull = player.getHealth() >= player.getMaxHealth();

        if (ticksSinceDamage >= NO_DAMAGE_TICKS && !healthFull) {
            if (wasHealing.add(uuid)) {
                world.spawnParticle(EnumParticleTypes.HEART, player.posX, player.posY + 1.5D, player.posZ,
                        5, 0.4D, 0.4D, 0.4D, 0.02D);
                world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, player.posX, player.posY + 1.0D, player.posZ,
                        8, 0.5D, 0.5D, 0.5D, 0.05D);
            }
            player.heal(HEAL_PER_TICK);
            if (player.ticksExisted % 20 == 0) {
                world.spawnParticle(EnumParticleTypes.HEART, player.posX, player.posY + 1.2D, player.posZ,
                        1, 0.3D, 0.3D, 0.3D, 0.01D);
            }
        } else {
            wasHealing.remove(uuid);
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayerMP) {
            lastDamageTick.remove(entity.getUniqueID());
            wasHealing.remove(entity.getUniqueID());
        }
    }
}
