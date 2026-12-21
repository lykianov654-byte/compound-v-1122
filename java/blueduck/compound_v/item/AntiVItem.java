package blueduck.compound_v.item;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.util.ExclusivePowers;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;

/** Anti-V: removes every Compound V power and failure effect. */
public class AntiVItem extends Item {
    public AntiVItem(String name) {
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
        return EnumRarity.UNCOMMON;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) {
            stripCompoundVEffects(entity);
            if (entity instanceof EntityPlayerMP) {
                ExclusivePowers.releaseAll((EntityPlayerMP) entity);
            }
            if (world instanceof WorldServer) {
                WorldServer ws = (WorldServer) world;
                ws.spawnParticle(EnumParticleTypes.SPELL_WITCH, entity.posX, entity.posY + entity.height * 0.5D, entity.posZ,
                        20, 0.3D, 0.5D, 0.3D, 0.05D);
                ws.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, entity.posX, entity.posY + 1.0D, entity.posZ,
                        5, 0.2D, 0.3D, 0.2D, 0.02D);
                ws.playSound(null, entity.posX, entity.posY, entity.posZ, SoundEvents.BLOCK_BREWING_STAND_BREW,
                        SoundCategory.PLAYERS, 1.0F, 0.8F);
            }
        }
        if (!(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        return stack;
    }

    public static void stripCompoundVEffects(EntityLivingBase entity) {
        List<Potion> toRemove = new ArrayList<Potion>();
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect) { // includes the failure effects
                toRemove.add(inst.getPotion());
            }
        }
        for (Potion potion : toRemove) {
            entity.removePotionEffect(potion);
        }
    }
}
