package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

public class CreativeFlightEffect extends CompoundVEffect {
    public CreativeFlightEffect() {
        super("creative_flight");
    }

    @Override
    public boolean canFly() {
        return true;
    }

    @Override
    public boolean preventsFallDamage() {
        return true;
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (arePowersSuppressed(entity) || !(entity instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) entity;
        if (!player.isCreative() && !player.isSpectator() && !player.capabilities.allowFlying) {
            player.capabilities.allowFlying = true;
            player.sendPlayerAbilities();
        }
        if (player.capabilities.isFlying && player.world instanceof WorldServer) {
            double speed = Math.sqrt(player.motionX * player.motionX + player.motionY * player.motionY
                    + player.motionZ * player.motionZ);
            if (speed > 0.05D) {
                ((WorldServer) player.world).spawnParticle(EnumParticleTypes.CLOUD, player.posX, player.posY, player.posZ,
                        (int) (1.0D + speed * 3.0D), 0.3D, 0.1D, 0.3D, 0.01D);
            }
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            if (!player.isCreative() && !player.isSpectator()) {
                player.capabilities.allowFlying = false;
                player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
            }
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        if (entity instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            if (!player.isCreative() && !player.isSpectator() && (player.capabilities.allowFlying || player.capabilities.isFlying)) {
                player.capabilities.allowFlying = false;
                player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
            }
        }
    }
}
