package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TeleportEffect extends CompoundVEffect {
    private static final Map<UUID, Long> cooldownUntil = new ConcurrentHashMap<UUID, Long>();

    public TeleportEffect() {
        super("teleport");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        WorldServer world = player.getServerWorld();
        UUID uuid = player.getUniqueID();
        long now = world.getTotalWorldTime();
        Long until = cooldownUntil.get(uuid);
        if (until != null && now < until) {
            int remaining = (int) ((until - now) / 20L);
            PowerUtil.msg(player, "msg.compound_v.teleport_cooldown", remaining);
            return;
        }

        RayTraceResult hit = player.rayTrace(this.getTeleportRange(), 1.0F);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            BlockPos target = hit.getBlockPos().offset(hit.sideHit);
            if (world.isAirBlock(target) && world.isAirBlock(target.up())) {
                world.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 1.0D, player.posZ,
                        30, 0.5D, 1.0D, 0.5D, 0.5D);
                double x = target.getX() + 0.5D;
                double y = target.getY();
                double z = target.getZ() + 0.5D;
                player.setPositionAndUpdate(x, y, z);
                if (Config.teleportCooldown > 0) {
                    cooldownUntil.put(uuid, now + Config.teleportCooldown);
                }
                world.spawnParticle(EnumParticleTypes.PORTAL, x, y + 1.0D, z, 30, 0.5D, 1.0D, 0.5D, 0.5D);
            }
        }
    }

    public int getTeleportRange() {
        return Config.teleportRange;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity != null) {
            cooldownUntil.remove(entity.getUniqueID());
        }
    }
}
