package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.effect.negative.BadCompoundVEffect;
import blueduck.compound_v.util.PowerUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Look at someone with a power and press the key to copy it for a while. */
public class MimicEffect extends CompoundVEffect {
    private static final double COPY_RANGE = 5.0D;
    private static final int COPY_COOLDOWN = 10;
    private static final Map<UUID, Long> copyCooldownUntil = new ConcurrentHashMap<UUID, Long>();

    public MimicEffect() {
        super("mimic");
    }

    @Override
    public PowerType getPowerType() {
        return PowerType.ACTIVE;
    }

    private static boolean isCopyable(PotionEffect inst) {
        return inst.getPotion() instanceof CompoundVEffect && !(inst.getPotion() instanceof MimicEffect)
                && !(inst.getPotion() instanceof BadCompoundVEffect);
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (isCopyable(inst)) {
                return; // already holding a copied power
            }
        }
        EntityLivingBase target = PowerUtil.getLookTarget(player, COPY_RANGE);
        PotionEffect targetEffect = null;
        if (target != null) {
            for (PotionEffect inst : target.getActivePotionEffects()) {
                if (isCopyable(inst)) {
                    targetEffect = inst;
                    break;
                }
            }
        }
        if (target == null || targetEffect == null) {
            PowerUtil.message(player, "\u00a77No power to copy in range");
            return;
        }
        WorldServer world = player.getServerWorld();
        player.addPotionEffect(new PotionEffect(targetEffect.getPotion(), Config.mimicDuration, targetEffect.getAmplifier(), false, false));
        copyCooldownUntil.put(player.getUniqueID(), world.getTotalWorldTime() + COPY_COOLDOWN);

        PowerUtil.particles(world, EnumParticleTypes.CLOUD, player.posX, player.posY + player.height * 0.5D, player.posZ, 20, 0.5D, 0.5D, 0.5D, 0.1D);
        PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + player.height * 0.5D, player.posZ, 15, 0.5D, 0.5D, 0.5D, 0.3D);
        PowerUtil.particles(world, EnumParticleTypes.CLOUD, target.posX, target.posY + target.height * 0.5D, target.posZ, 10, 0.3D, 0.3D, 0.3D, 0.05D);
        PowerUtil.sound(world, player, SoundEvents.BLOCK_BREWING_STAND_BREW, 1.0F, 0.8F);
        PowerUtil.sound(world, player, SoundEvents.ENTITY_ENDERMEN_TELEPORT, 0.6F, 1.2F);
        PowerUtil.message(player, "\u00a7b\u00a7lPower copied!");
    }

    /** The power this player is currently borrowing, or null (also null right after copying). */
    public static PotionEffect getCopiedEffect(EntityPlayer player) {
        Long cooldown = copyCooldownUntil.get(player.getUniqueID());
        if (cooldown != null && player.world.getTotalWorldTime() < cooldown) {
            return null;
        }
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (isCopyable(inst)) {
                return inst;
            }
        }
        return null;
    }
}
