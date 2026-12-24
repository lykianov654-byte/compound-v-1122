package blueduck.compound_v.item;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.api.CompoundVUpgrades;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.MimicEffect;
import blueduck.compound_v.effect.PowerAbsorptionEffect;
import blueduck.compound_v.util.ExclusivePowers;
import blueduck.compound_v.effect.negative.BadCompoundVEffect;
import blueduck.compound_v.registry.CompoundVEffectMatrix;
import blueduck.compound_v.registry.ModPotions;
import blueduck.compound_v.util.CompoundVEffectGiver;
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
import java.util.List;
import java.util.Random;

/** V1: grants a strong power at max level, or pushes the powers you already have to their maximum. */
public class V1Item extends Item {
    public V1Item(String name) {
        this.setRegistryName(CompoundVMod.MODID, name);
        this.setUnlocalizedName(CompoundVMod.MODID + "." + name);
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.FOOD);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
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
        return EnumRarity.EPIC;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) {
            if (this.hasCompVAlready(entity)) {
                this.upgradeToMaxLevel(entity);
            } else if (!CompoundVEffectMatrix.V1_EFFECT_MATRIX.isEmpty()) {
                List<CompoundVEffectGiver> pool = CompoundVEffectMatrix.V1_EFFECT_MATRIX;
                if (ExclusivePowers.enabled() && entity instanceof EntityPlayerMP) {
                    EntityPlayerMP sp = (EntityPlayerMP) entity;
                    List<CompoundVEffectGiver> filtered = new ArrayList<CompoundVEffectGiver>();
                    for (CompoundVEffectGiver g : pool) {
                        if (ExclusivePowers.isAvailable(sp.getServer(), g.potion, sp.getUniqueID())) {
                            filtered.add(g);
                        }
                    }
                    pool = filtered;
                }
                if (!pool.isEmpty()) {
                    Random rand = world.rand;
                    pool.get(rand.nextInt(pool.size())).applyMaxLevel(entity);
                }
            }
        }
        if (!(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        return stack;
    }

    private boolean hasCompVAlready(EntityLivingBase entity) {
        return CompoundVEffect.hasAnyPower(entity);
    }

    private void upgradeToMaxLevel(EntityLivingBase entity) {
        java.util.Map<Potion, Potion> upgrades = new java.util.HashMap<Potion, Potion>(CompoundVUpgrades.getRegisteredPaths());
        List<PotionEffect> toUpgrade = new ArrayList<PotionEffect>();
        List<PotionEffect> toPromote = new ArrayList<PotionEffect>();
        boolean hasMimic = entity.isPotionActive(ModPotions.MIMIC);

        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect && !(inst.getPotion() instanceof BadCompoundVEffect)
                    && (!hasMimic || inst.getPotion() instanceof MimicEffect)) {
                if (upgrades.containsKey(inst.getPotion())) {
                    toPromote.add(inst);
                } else {
                    toUpgrade.add(inst);
                }
            }
        }

        for (PotionEffect old : toPromote) {
            Potion from = old.getPotion();
            Potion to = upgrades.get(from);
            if (Config.powerCapBlocksUpgrades && ExclusivePowers.enabled() && entity instanceof EntityPlayerMP
                    && !ExclusivePowers.isAvailable(((EntityPlayerMP) entity).getServer(), to, entity.getUniqueID())) {
                continue;
            }
            if (from == ModPotions.POWER_ABSORPTION) {
                PowerAbsorptionEffect.clearCharge(entity.getUniqueID());
            }
            entity.removePotionEffect(from);
            if (!entity.isPotionActive(to)) {
                int max = Math.max(0, CompoundVEffectMatrix.getMaxLevel(to));
                entity.addPotionEffect(new PotionEffect(to, ModPotions.PERMANENT_DURATION, max, false, false));
            }
        }

        for (PotionEffect old : toUpgrade) {
            int current = old.getAmplifier();
            int maxLevel = ((CompoundVEffect) old.getPotion()).getMaxAmplifier();
            // never lower a level (e.g. a power given by command above its normal maximum)
            int target = Math.max(current, maxLevel);
            // optional "overcharge": one level above the normal maximum, not more (default off in the config)
            if (Config.v1LevelUpMaxed && maxLevel >= 1 && current >= maxLevel) {
                target = Math.max(current, maxLevel + 1);
            }
            entity.removePotionEffect(old.getPotion());
            entity.addPotionEffect(new PotionEffect(old.getPotion(), ModPotions.PERMANENT_DURATION, target, false, false));
        }
    }
}
