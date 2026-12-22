package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import blueduck.compound_v.registry.CompoundVEffectMatrix;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class of every Compound V power. In 1.12.2 a power is a {@link Potion}; permanent powers are
 * potion effects with a huge duration (see ModPotions.PERMANENT_DURATION).
 */
public class CompoundVEffect extends IconPotion {
    private static final ThreadLocal<Boolean> POWER_DAMAGE = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };

    public CompoundVEffect(String name) {
        this(name, false);
    }

    protected CompoundVEffect(String name, boolean bad) {
        super(name, bad, 1333402);
    }

    // ------------------------------------------------------------------ tick

    /** Called by the potion system on both sides; powers only act on the server. */
    @Override
    public final void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote && entity.isEntityAlive()) {
            this.tick(entity, amplifier);
        }
    }

    /** Server-side periodic tick of the power (original: applyEffectTick). */
    public void tick(EntityLivingBase entity, int amplifier) {
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int k = 100 >> amplifier;
        return k > 0 ? duration % k == 0 : true;
    }

    @Override
    public boolean isInstant() {
        return false;
    }

    /** Powers cannot be cured with milk. */
    @Override
    public List<ItemStack> getCurativeItems() {
        return new ArrayList<ItemStack>();
    }

    // ------------------------------------------------------------------ type / tier

    public PowerType getPowerType() {
        return PowerType.PASSIVE;
    }

    public PowerTier getPowerTier() {
        return Config.getEffectTier(this);
    }

    public double getDamageReduction(int amplifier) {
        return this.getPowerTier().getDamageReduction(amplifier);
    }

    public double getStrengthMultiplier(int amplifier) {
        return this.getPowerTier().getStrengthMultiplier(amplifier);
    }

    public double getKnockbackReduction(int amplifier) {
        return this.getPowerTier().getKnockbackReduction(amplifier);
    }

    public double getKnockbackDealtMultiplier(int amplifier) {
        return this.getPowerTier().getKnockbackDealtMultiplier(amplifier);
    }

    /**
     * Called every few ticks while this power is switched off (virus, nullification field, radiation)
     * and when its owner dies: undo whatever the power left behind (speed, flight, charged state ...).
     */
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
    }

    /** Highest amplifier a serum can raise this power to (level - 1). */
    public int getMaxAmplifier() {
        return Math.max(0, CompoundVEffectMatrix.getMaxLevel(this));
    }

    // ------------------------------------------------------------------ activation (power key)

    public void activate(EntityPlayerMP player, int amplifier) {
    }

    public void holdActivate(EntityPlayerMP player, int amplifier) {
    }

    public void onRelease(EntityPlayerMP player, int amplifier) {
    }

    public boolean usesScroll(EntityPlayerMP player) {
        return this.usesScrollWheel();
    }

    /** Client-safe: does this power want the mouse wheel while the power key is held? */
    public boolean usesScrollWheel() {
        return false;
    }

    public void scrollAdjust(EntityPlayerMP player, int amplifier, int dir) {
    }

    public boolean canFly() {
        return false;
    }

    /** Powers that cancel fall damage (flight, leap ...). */
    public boolean preventsFallDamage() {
        return false;
    }

    // ------------------------------------------------------------------ suppression

    public static boolean arePowersSuppressed(EntityLivingBase entity) {
        return arePowersSuppressed(entity, null);
    }

    /** Powers are off while the entity has the virus, is inside a nullification field, or is badly irradiated. */
    public static boolean arePowersSuppressed(EntityLivingBase entity, Potion power) {
        if (hasVirus(entity)) {
            return true;
        }
        if (entity.isPotionActive(ModPotions.NULLIFIED) && !isKeptUnderNullify(power)) {
            return true;
        }
        if (Config.irradiationWeakensSupes && !isIrradiationImmune(power)) {
            PotionEffect irradiated = entity.getActivePotionEffect(ModPotions.IRRADIATED);
            if (irradiated != null && irradiated.getAmplifier() >= Config.irradiationWeakenMinLevel) {
                return true;
            }
        }
        return false;
    }

    /** Only the virus also switches off the passive stats (damage reduction, strength, knockback). */
    public static boolean areStatsSuppressed(EntityLivingBase entity) {
        return hasVirus(entity);
    }

    public static boolean hasVirus(EntityLivingBase entity) {
        boolean player = entity instanceof EntityPlayer;
        if (player && !Config.virusDisablesPlayerPowers) {
            return false;
        }
        if (!player && !Config.virusDisablesMobPowers) {
            return false;
        }
        return entity.isPotionActive(ModPotions.VIRUS);
    }

    public static boolean isKeptUnderNullify(Potion power) {
        return power != null && Config.nullifyKeepsCombatBuffs && Config.isNullifyKept(power);
    }

    public static boolean isIrradiationImmune(Potion power) {
        return power != null && Config.isIrradiationImmune(power);
    }

    public boolean isSuppressedFor(EntityLivingBase entity) {
        return arePowersSuppressed(entity, this);
    }

    // ------------------------------------------------------------------ "power damage" marker

    public static void beginPowerDamage() {
        POWER_DAMAGE.set(Boolean.TRUE);
    }

    public static void endPowerDamage() {
        POWER_DAMAGE.set(Boolean.FALSE);
    }

    public static boolean isPowerDamage() {
        return POWER_DAMAGE.get();
    }

    /** Damage dealt by a power: it must not be multiplied by the attacker's strength again. */
    public static boolean powerHurt(EntityLivingBase target, DamageSource source, float amount) {
        beginPowerDamage();
        try {
            return target.attackEntityFrom(source, amount);
        } finally {
            endPowerDamage();
        }
    }

    // ------------------------------------------------------------------ helpers

    public static boolean hasAnyPower(EntityLivingBase entity) {
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ enums

    public enum PowerType {
        PASSIVE,
        ACTIVE
    }

    public enum PowerTier {
        SP, S, A, B, C, D;

        public double getDamageReduction(int amplifier) {
            return Math.max(0.0D, Config.tierStat(this, 0) + amplifier * Config.tierStat(this, 1));
        }

        public double getStrengthMultiplier(int amplifier) {
            return Math.max(0.0D, Config.tierStat(this, 2) + amplifier * Config.tierStat(this, 3));
        }

        public double getKnockbackReduction(int amplifier) {
            return Math.max(0.0D, Config.tierStat(this, 4) + amplifier * Config.tierStat(this, 5));
        }

        public double getKnockbackDealtMultiplier(int amplifier) {
            return Math.max(0.0D, Config.tierStat(this, 6) + amplifier * Config.tierStat(this, 7));
        }
    }
}
