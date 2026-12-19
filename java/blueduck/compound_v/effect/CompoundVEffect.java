package blueduck.compound_v.effect;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class of every Compound V power. In 1.12.2 a power is a {@link Potion}; permanent powers are
 * potion effects with a huge duration (see ModPotions.PERMANENT_DURATION).
 */
public class CompoundVEffect extends Potion {
    private static final ThreadLocal<Boolean> POWER_DAMAGE = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };

    private final ResourceLocation icon;
    public final String effectName;

    public CompoundVEffect(String name) {
        this(name, false);
    }

    protected CompoundVEffect(String name, boolean bad) {
        super(bad, 1333402);
        this.effectName = name;
        this.setRegistryName(CompoundVMod.MODID, name);
        this.setPotionName("effect." + CompoundVMod.MODID + "." + name);
        this.icon = new ResourceLocation(CompoundVMod.MODID, "textures/mob_effect/" + name + ".png");
    }

    // ------------------------------------------------------------------ tick

    /** Called by the potion system on both sides; powers only act on the server. */
    @Override
    public final void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote) {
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

    // ------------------------------------------------------------------ activation (power key)

    public void activate(EntityPlayerMP player, int amplifier) {
    }

    public void holdActivate(EntityPlayerMP player, int amplifier) {
    }

    public void onRelease(EntityPlayerMP player, int amplifier) {
    }

    public boolean usesScroll(EntityPlayerMP player) {
        return false;
    }

    public void scrollAdjust(EntityPlayerMP player, int amplifier, int dir) {
    }

    public boolean canFly() {
        return false;
    }

    // ------------------------------------------------------------------ suppression hooks
    // Virus / Nullify are not ported yet, so nothing suppresses powers. Kept as the single place to add it.

    public static boolean arePowersSuppressed(EntityLivingBase entity) {
        return false;
    }

    public static boolean areStatsSuppressed(EntityLivingBase entity) {
        return false;
    }

    public boolean isSuppressedFor(EntityLivingBase entity) {
        return arePowersSuppressed(entity);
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

    // ------------------------------------------------------------------ icon (custom 18x18 texture)

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        this.drawIcon(mc, x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        this.drawIcon(mc, x + 3, y + 3, alpha);
    }

    @SideOnly(Side.CLIENT)
    private void drawIcon(Minecraft mc, int x, int y, float alpha) {
        mc.getTextureManager().bindTexture(this.icon);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 18, 18, 18.0F, 18.0F);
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
