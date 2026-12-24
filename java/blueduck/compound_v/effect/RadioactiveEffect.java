package blueduck.compound_v.effect;

import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Toggleable aura that irradiates everything nearby but not its owner. Uses the mod's own Irradiated effect. */
public class RadioactiveEffect extends CompoundVEffect {
    private static final double OUTER_RANGE = 12.0D;
    private static final double MID_RANGE = 8.0D;
    private static final double INNER_RANGE = 4.0D;
    private static final int IRRADIATE_DURATION = 300;
    private static final Set<UUID> activeAuras = ConcurrentHashMap.newKeySet();

    public RadioactiveEffect() {
        super("radioactive");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    public static boolean isAuraActive(UUID uuid) {
        return activeAuras.contains(uuid);
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        UUID uuid = player.getUniqueID();
        if (activeAuras.remove(uuid)) {
            PowerUtil.msg(player, "msg.compound_v.radioactive_off");
        } else {
            activeAuras.add(uuid);
            PowerUtil.msg(player, "msg.compound_v.radioactive_on");
        }
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        if (!(entity instanceof EntityPlayer)) {
            return; // only players have a toggleable aura
        }
        EntityPlayer player = (EntityPlayer) entity;
        if (!activeAuras.contains(player.getUniqueID())) {
            return;
        }
        // the owner of the aura is immune to radiation (see IrradiatedEffect), so it is not applied to them
        for (EntityLivingBase target : PowerUtil.getLivingAround(player, OUTER_RANGE)) {
            double dist = target.getDistance(player);
            int level;
            if (dist <= INNER_RANGE) {
                level = 2;
            } else if (dist <= MID_RANGE) {
                level = 1;
            } else {
                level = 0;
            }
            target.addPotionEffect(new PotionEffect(ModPotions.IRRADIATED, IRRADIATE_DURATION, level, false, true));
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        activeAuras.remove(entity.getUniqueID());
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            activeAuras.remove(entity.getUniqueID());
        }
    }
}
