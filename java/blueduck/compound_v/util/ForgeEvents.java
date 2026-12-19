package blueduck.compound_v.util;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.BerserkerEffect;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.EnhancedRegenEffect;
import blueduck.compound_v.effect.LifestealEffect;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryTable;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Combat rules of the powers: damage reduction, strength, knockback, invincibility, lifesteal ... */
@Mod.EventBusSubscriber(modid = CompoundVMod.MODID)
public class ForgeEvents {
    private static final Set<UUID> lifestealHealing = ConcurrentHashMap.newKeySet();

    /** Has the power and nothing suppresses it. */
    private static boolean has(EntityLivingBase entity, Potion power) {
        return entity.isPotionActive(power) && !CompoundVEffect.arePowersSuppressed(entity);
    }

    private static boolean isMeleeType(DamageSource src) {
        return "player".equals(src.getDamageType()) || "mob".equals(src.getDamageType());
    }

    /** Flat damage bonus of the vanilla Strength potion (+3 per level), which must not be multiplied. */
    private static float vanillaStrengthBonus(EntityLivingBase entity) {
        PotionEffect str = entity.getActivePotionEffect(MobEffects.STRENGTH);
        return str == null ? 0.0F : 3.0F * (str.getAmplifier() + 1);
    }

    // ------------------------------------------------------------------ damage taken / dealt

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote) {
            return;
        }
        DamageSource src = event.getSource();
        Entity trueSource = src.getTrueSource();
        boolean isVoid = src == DamageSource.OUT_OF_WORLD;
        boolean isFall = src == DamageSource.FALL;

        // Instakill meets Invincible: nobody gets hurt, both are thrown back.
        if (trueSource instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) trueSource;
            if (has(attacker, ModPotions.INSTAKILL) && has(victim, ModPotions.INVINCIBLE)) {
                event.setAmount(0.0F);
                shockwave(attacker, victim);
                return;
            }
        }

        if (!isVoid && has(victim, ModPotions.INVINCIBLE)) {
            event.setAmount(0.0F);
            return;
        }
        if (isFall && has(victim, ModPotions.CREATIVE_FLIGHT)) {
            event.setAmount(0.0F);
            return;
        }
        if (has(victim, ModPotions.PROJECTILE_IMMUNITY)
                && (src.isProjectile() || src.getImmediateSource() instanceof IProjectile)) {
            event.setAmount(0.0F);
            return;
        }

        // Damage reduction of the tier(s)
        if (!isVoid && !CompoundVEffect.areStatsSuppressed(victim) && CompoundVEffect.hasAnyPower(victim)) {
            double multiplier;
            if (victim instanceof EntityPlayer) {
                multiplier = 1.0D;
                for (PotionEffect inst : new ArrayList<PotionEffect>(victim.getActivePotionEffects())) {
                    if (inst.getPotion() instanceof CompoundVEffect) {
                        double dr = ((CompoundVEffect) inst.getPotion()).getDamageReduction(inst.getAmplifier());
                        if (dr < multiplier) {
                            multiplier = dr;
                        }
                    }
                }
            } else if (victim instanceof IMob) {
                multiplier = Config.mobDamageReduction;
            } else {
                multiplier = Config.friendlyMobDamageReduction;
            }
            event.setAmount((float) (event.getAmount() * multiplier));
        }

        // Strength of the attacker
        if (!CompoundVEffect.isPowerDamage() && trueSource instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) trueSource;
            boolean direct = src.getImmediateSource() == attacker;

            if ("player".equals(src.getDamageType()) && attacker instanceof EntityPlayer && direct
                    && !CompoundVEffect.areStatsSuppressed(attacker)) {
                double best = 1.0D;
                for (PotionEffect inst : new ArrayList<PotionEffect>(attacker.getActivePotionEffects())) {
                    if (inst.getPotion() instanceof CompoundVEffect) {
                        double str = ((CompoundVEffect) inst.getPotion()).getStrengthMultiplier(inst.getAmplifier());
                        if (str > best) {
                            best = str;
                        }
                    }
                }
                if (best > 1.0D) {
                    float bonus = vanillaStrengthBonus(attacker);
                    float base = Math.max(0.0F, event.getAmount() - bonus);
                    event.setAmount((float) (base * best) + bonus);
                }
                if (has(attacker, ModPotions.INSTAKILL)) {
                    event.setAmount(Float.MAX_VALUE);
                }
            } else if ("mob".equals(src.getDamageType()) && !(attacker instanceof EntityPlayer) && direct
                    && !CompoundVEffect.areStatsSuppressed(attacker) && CompoundVEffect.hasAnyPower(attacker)) {
                double mult = attacker instanceof IMob ? Config.mobStrengthMultiplier : Config.friendlyMobStrengthMultiplier;
                float bonus = vanillaStrengthBonus(attacker);
                float base = Math.max(0.0F, event.getAmount() - bonus);
                event.setAmount((float) (base * mult) + bonus);
            }
        }

        // Berserker: the lower the health, the harder the hit
        if (!CompoundVEffect.isPowerDamage() && isMeleeType(src) && trueSource instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) trueSource;
            if (src.getImmediateSource() == attacker && has(attacker, ModPotions.BERSERKER)) {
                float multiplier = BerserkerEffect.getDamageMultiplier(attacker);
                event.setAmount(event.getAmount() * multiplier);
                if (attacker instanceof EntityPlayerMP && multiplier > 1.05F) {
                    ((EntityPlayerMP) attacker).sendStatusMessage(
                            new TextComponentString(String.format("\u00a7c%.1fx damage", multiplier)), true);
                }
            }
        }

        // Enhanced regeneration pauses after taking damage
        if (victim instanceof EntityPlayerMP && victim.isPotionActive(ModPotions.ENHANCED_REGEN) && event.getAmount() > 0.0F) {
            EnhancedRegenEffect.onPlayerDamaged(victim.getUniqueID(), victim.world.getTotalWorldTime());
        }
    }

    private static void shockwave(EntityLivingBase attacker, EntityLivingBase victim) {
        double dx = victim.posX - attacker.posX;
        double dz = victim.posZ - attacker.posZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4D) {
            dx = 1.0D;
            dz = 0.0D;
            len = 1.0D;
        }
        dx /= len;
        dz /= len;
        double strength = 3.0D;
        double upward = 0.8D;
        victim.motionX = dx * strength;
        victim.motionY = upward;
        victim.motionZ = dz * strength;
        victim.velocityChanged = true;
        attacker.motionX = -dx * strength;
        attacker.motionY = upward;
        attacker.motionZ = -dz * strength;
        attacker.velocityChanged = true;

        if (victim.world instanceof WorldServer) {
            WorldServer ws = (WorldServer) victim.world;
            double midX = (attacker.posX + victim.posX) / 2.0D;
            double midY = (attacker.posY + victim.posY) / 2.0D + 1.0D;
            double midZ = (attacker.posZ + victim.posZ) / 2.0D;
            for (int i = 0; i < 24; i++) {
                double angle = (Math.PI * 2.0D) * i / 24.0D;
                for (double r = 0.5D; r < 3.0D; r += 0.8D) {
                    ws.spawnParticle(EnumParticleTypes.CLOUD, midX + Math.cos(angle) * r, midY, midZ + Math.sin(angle) * r,
                            1, 0.05D, 0.1D, 0.05D, 0.02D);
                }
            }
            ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, midX, midY, midZ, 3, 0.5D, 0.3D, 0.5D, 0.0D);
            ws.playSound(null, midX, midY, midZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.0F, 0.5F);
        }
    }

    // ------------------------------------------------------------------ knockback

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (!CompoundVEffect.areStatsSuppressed(victim)) {
            if (has(victim, ModPotions.INVINCIBLE)) {
                event.setStrength(0.0F);
            } else if (CompoundVEffect.hasAnyPower(victim)) {
                if (victim instanceof EntityPlayer) {
                    double best = 1.0D;
                    for (PotionEffect inst : new ArrayList<PotionEffect>(victim.getActivePotionEffects())) {
                        if (inst.getPotion() instanceof CompoundVEffect) {
                            double kb = ((CompoundVEffect) inst.getPotion()).getKnockbackReduction(inst.getAmplifier());
                            if (kb < best) {
                                best = kb;
                            }
                        }
                    }
                    event.setStrength((float) (event.getOriginalStrength() * best));
                } else if (victim instanceof IMob) {
                    event.setStrength((float) (event.getOriginalStrength() * Config.mobKnockbackReduction));
                } else {
                    event.setStrength((float) (event.getOriginalStrength() * Config.friendlyMobKnockbackReduction));
                }
            }
        }

        Entity attackerEntity = event.getAttacker();
        if (attackerEntity instanceof EntityLivingBase && !CompoundVEffect.areStatsSuppressed((EntityLivingBase) attackerEntity)) {
            EntityLivingBase attacker = (EntityLivingBase) attackerEntity;
            double best = 1.0D;
            for (PotionEffect inst : new ArrayList<PotionEffect>(attacker.getActivePotionEffects())) {
                if (inst.getPotion() instanceof CompoundVEffect) {
                    double kbd = ((CompoundVEffect) inst.getPotion()).getKnockbackDealtMultiplier(inst.getAmplifier());
                    if (kbd > best) {
                        best = kbd;
                    }
                }
            }
            if (best != 1.0D) {
                event.setStrength((float) (event.getStrength() * best));
            }
        }
    }

    // ------------------------------------------------------------------ lifesteal

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (LifestealEffect.suppressesNaturalRegen(entity) && !lifestealHealing.contains(entity.getUniqueID())) {
            if (Config.lifestealBlocksAllHealing) {
                event.setCanceled(true);
            } else if (entity instanceof EntityPlayer && ((EntityPlayer) entity).getFoodStats().getFoodLevel() >= 18) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        DamageSource src = event.getSource();
        if (!isMeleeType(src) || !(src.getTrueSource() instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase attacker = (EntityLivingBase) src.getTrueSource();
        EntityLivingBase victim = event.getEntityLiving();
        if (attacker.world.isRemote || attacker == victim || !has(attacker, ModPotions.LIFESTEAL)) {
            return;
        }
        PotionEffect inst = attacker.getActivePotionEffect(ModPotions.LIFESTEAL);
        int amp = inst != null ? inst.getAmplifier() : 0;
        float heal = (float) (event.getAmount() * LifestealEffect.getHealFraction(amp));
        if (heal > 0.0F && attacker.getHealth() < attacker.getMaxHealth()) {
            lifestealHealing.add(attacker.getUniqueID());
            try {
                attacker.heal(heal);
            } finally {
                lifestealHealing.remove(attacker.getUniqueID());
            }
            if (attacker.world instanceof WorldServer) {
                ((WorldServer) attacker.world).spawnParticle(EnumParticleTypes.HEART, attacker.posX,
                        attacker.posY + attacker.height * 0.8D, attacker.posZ, 1, 0.3D, 0.3D, 0.3D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------------ flight

    /** Keeps the flight ability of a power holder alive (it is lost on dimension change / respawn clone). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.ticksExisted % 20 != 0 || CompoundVEffect.arePowersSuppressed(player)) {
            return;
        }
        if (!player.capabilities.allowFlying && !player.isCreative() && !player.isSpectator() && hasFlightPower(player)) {
            player.capabilities.allowFlying = true;
            player.sendPlayerAbilities();
        }
    }

    public static boolean hasFlightPower(EntityLivingBase entity) {
        for (PotionEffect inst : entity.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect && ((CompoundVEffect) inst.getPotion()).canFly()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ loot

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String table = event.getName().toString();
        if ("minecraft:chests/end_city_treasure".equals(table)) {
            if (Config.addToEndCities) {
                inject(event, "compound_and_temp_v", 8);
            }
            if (Config.addV1ToEndCities) {
                inject(event, "v1", 3);
            }
        } else if ("minecraft:chests/nether_bridge".equals(table)) {
            if (Config.addToNetherFortress) {
                inject(event, "temp_v", 5);
            }
        } else if ("minecraft:chests/woodland_mansion".equals(table)) {
            if (Config.addToWoodlandMansion) {
                inject(event, "compound_and_temp_v", 8);
            }
            if (Config.addV1ToWoodlandMansion) {
                inject(event, "v1", 2);
            }
        }
    }

    /** Adds a pool that rolls the given Compound V loot table with a small chance (weight vs. 300). */
    private static void inject(LootTableLoadEvent event, String ref, int weight) {
        String name = CompoundVMod.MODID + "_" + ref;
        LootCondition[] none = new LootCondition[0];
        LootEntry[] entries = new LootEntry[] {
                new LootEntryTable(new ResourceLocation(CompoundVMod.MODID, "chests/" + ref), weight, 0, none, name),
                new LootEntryEmpty(300, 0, none, name + "_empty")
        };
        event.getTable().addPool(new LootPool(entries, none, new RandomValueRange(1.0F), new RandomValueRange(0.0F), name));
    }
}
