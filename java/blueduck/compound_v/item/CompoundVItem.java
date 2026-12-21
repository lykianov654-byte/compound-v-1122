package blueduck.compound_v.item;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.LevelTierEffect;
import blueduck.compound_v.effect.MimicEffect;
import blueduck.compound_v.effect.GenericEffect;
import blueduck.compound_v.registry.CompoundVEffectMatrix;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.CompoundVEffectGiver;
import blueduck.compound_v.util.ExclusivePowers;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Compound V (permanent) and Temp V (temporary). */
public class CompoundVItem extends Item {
    private final boolean permanent;

    public CompoundVItem(String name, boolean permanent) {
        this.permanent = permanent;
        this.setRegistryName(CompoundVMod.MODID, name);
        this.setUnlocalizedName(CompoundVMod.MODID + "." + name);
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.FOOD);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) {
            this.drink(entity, world.rand);
        }
        if (!(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        return stack;
    }

    private void drink(EntityLivingBase entity, Random rand) {
        if (this.permanent && this.hasTempCompV(entity)) {
            this.upgradeTempToPermanent(entity);
        } else if (!this.permanent && this.hasTempCompV(entity)) {
            this.refreshTempDuration(entity);
        } else if (this.permanent && Config.levelUpOnDrink && this.hasPermanentCompV(entity)) {
            this.levelUpCurrentEffects(entity);
        } else if (!this.hasCompVAlready(entity)) {
            double badChance = this.permanent ? Config.badOutcomeChance : Config.tempVBadOutcomeChance;
            boolean isBad = rand.nextDouble() < badChance;
            if (isBad) {
                if (!CompoundVEffectMatrix.FAILURE_MATRIX.isEmpty()) {
                    CompoundVEffectGiver giver = CompoundVEffectMatrix.FAILURE_MATRIX
                            .get(rand.nextInt(CompoundVEffectMatrix.FAILURE_MATRIX.size()));
                    giver.apply(entity, this.permanent);
                }
            } else {
                boolean multiEnabled = this.permanent ? Config.enableMultiPowers : Config.tempVEnableMultiPowers;
                int maxCount = this.permanent ? Config.multiPowerMaxCount : Config.tempVMultiPowerMaxCount;
                int powerCount = multiEnabled ? 1 + rand.nextInt(maxCount) : 1;
                this.rollDistinctPowers(entity, rand, powerCount, this.permanent);
            }
        }
    }

    /** A power borrowed with Mimic is not "really" owned: it must not be levelled up or made permanent. */
    private boolean isMimickedCopy(EntityLivingBase entity, PotionEffect inst) {
        return !(inst.getPotion() instanceof MimicEffect) && entity.isPotionActive(ModPotions.MIMIC);
    }

    private boolean hasTempCompV(EntityLivingBase entity) {
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect && !ModPotions.isPermanent(inst) && !this.isMimickedCopy(entity, inst)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPermanentCompV(EntityLivingBase entity) {
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect && ModPotions.isPermanent(inst) && !this.isMimickedCopy(entity, inst)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasCompVAlready(EntityLivingBase entity) {
        return CompoundVEffect.hasAnyPower(entity);
    }

    private List<PotionEffect> collect(EntityLivingBase entity, boolean wantPermanent) {
        List<PotionEffect> list = new ArrayList<PotionEffect>();
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect && ModPotions.isPermanent(inst) == wantPermanent
                    && !this.isMimickedCopy(entity, inst)) {
                list.add(inst);
            }
        }
        return list;
    }

    private void levelUpCurrentEffects(EntityLivingBase entity) {
        for (PotionEffect old : this.collect(entity, true)) {
            int maxLevel;
            if (old.getPotion() instanceof GenericEffect) {
                maxLevel = LevelTierEffect.maxTierAmplifier();
            } else {
                maxLevel = CompoundVEffectMatrix.getMaxLevel(old.getPotion());
            }
            int current = old.getAmplifier();
            int target = maxLevel >= 0 ? Math.min(current + 1, maxLevel) : current;
            if (target > current) {
                entity.removePotionEffect(old.getPotion());
                entity.addPotionEffect(new PotionEffect(old.getPotion(), ModPotions.PERMANENT_DURATION, target, false, false));
            }
        }
    }

    private void upgradeTempToPermanent(EntityLivingBase entity) {
        for (PotionEffect old : this.collect(entity, false)) {
            entity.removePotionEffect(old.getPotion());
            entity.addPotionEffect(new PotionEffect(old.getPotion(), ModPotions.PERMANENT_DURATION, old.getAmplifier(), false, false));
        }
    }

    private void refreshTempDuration(EntityLivingBase entity) {
        for (PotionEffect old : this.collect(entity, false)) {
            entity.removePotionEffect(old.getPotion());
            entity.addPotionEffect(new PotionEffect(old.getPotion(), Config.tempVDuration, old.getAmplifier(), false, false));
        }
    }

    private void rollDistinctPowers(EntityLivingBase entity, Random rand, int count, boolean permanent) {
        List<CompoundVEffectGiver> pool = CompoundVEffectMatrix.EFFECT_MATRIX;
        if (pool.isEmpty()) {
            return;
        }
        if (ExclusivePowers.enabled() && entity instanceof EntityPlayerMP) {
            EntityPlayerMP sp = (EntityPlayerMP) entity;
            List<CompoundVEffectGiver> filtered = new ArrayList<CompoundVEffectGiver>();
            for (CompoundVEffectGiver g : pool) {
                if (ExclusivePowers.isAvailable(sp.getServer(), g.potion, sp.getUniqueID())) {
                    filtered.add(g);
                }
            }
            if (filtered.isEmpty()) {
                this.applyExclusiveFallback(sp, rand, permanent);
                return;
            }
            pool = filtered;
        }
        Set<Potion> rolled = new HashSet<Potion>();
        List<CompoundVEffectGiver> toApply = new ArrayList<CompoundVEffectGiver>();
        boolean hasActive = false;
        int attempts = 0;
        int maxAttempts = count * 30;

        while (rolled.size() < count && attempts < maxAttempts) {
            attempts++;
            CompoundVEffectGiver giver = pool.get(rand.nextInt(pool.size()));
            if (rolled.contains(giver.potion)) {
                continue;
            }
            boolean isActive = giver.potion instanceof CompoundVEffect
                    && ((CompoundVEffect) giver.potion).getPowerType() == CompoundVEffect.PowerType.ACTIVE;
            // never combine two powers that both need the power key
            if (count > 1 && hasActive && isActive) {
                continue;
            }
            rolled.add(giver.potion);
            toApply.add(giver);
            if (isActive) {
                hasActive = true;
            }
            if (giver.potion == ModPotions.MIMIC) {
                // Mimic is always the only power it comes with
                toApply.clear();
                toApply.add(giver);
                break;
            }
        }

        for (CompoundVEffectGiver giver : toApply) {
            giver.apply(entity, permanent);
        }
    }

    private void applyExclusiveFallback(EntityPlayerMP player, Random rand, boolean permanent) {
        if ("FAILURE".equalsIgnoreCase(Config.exclusiveFallbackMode)) {
            if (!CompoundVEffectMatrix.FAILURE_MATRIX.isEmpty()) {
                CompoundVEffectMatrix.FAILURE_MATRIX.get(rand.nextInt(CompoundVEffectMatrix.FAILURE_MATRIX.size())).apply(player, permanent);
            }
            return;
        }
        Potion fallback = Config.getFallbackPower();
        if (fallback != null) {
            for (CompoundVEffectGiver g : CompoundVEffectMatrix.EFFECT_MATRIX) {
                if (g.potion == fallback) {
                    g.apply(player, permanent);
                    return;
                }
            }
        }
    }
}
