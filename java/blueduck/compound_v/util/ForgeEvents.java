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
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.conditions.RandomChance;
import net.minecraft.world.storage.loot.functions.LootFunction;
import blueduck.compound_v.registry.ModItems;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraft.entity.monster.EntityElderGuardian;
import net.minecraft.entity.item.EntityItem;
import blueduck.compound_v.effect.LeapEffect;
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

import blueduck.compound_v.effect.AimlockEffect;
import blueduck.compound_v.effect.HealingEffect;
import blueduck.compound_v.effect.LuckEffect;
import blueduck.compound_v.effect.NullifyEffect;
import blueduck.compound_v.effect.PowerAbsorptionEffect;
import blueduck.compound_v.effect.PyrokinesisEffect;
import blueduck.compound_v.effect.negative.BadCompoundVEffect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraft.world.World;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        if (isFall && !CompoundVEffect.arePowersSuppressed(victim)) {
            for (PotionEffect inst : new ArrayList<PotionEffect>(victim.getActivePotionEffects())) {
                if (inst.getPotion() instanceof CompoundVEffect && ((CompoundVEffect) inst.getPotion()).preventsFallDamage()) {
                    event.setAmount(0.0F);
                    return;
                }
            }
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
                    PowerUtil.msg((EntityPlayerMP) attacker, "msg.compound_v.berserker", String.format("%.1f", multiplier));
                }
            }
        }

        // Power Absorption soaks up damage (a fall is absorbed completely)
        if (victim instanceof EntityPlayerMP && victim.isPotionActive(ModPotions.POWER_ABSORPTION) && event.getAmount() > 0.0F) {
            PowerAbsorptionEffect.addCharge(victim.getUniqueID(), event.getAmount());
            if (isFall) {
                event.setAmount(0.0F);
            }
        }

        // Healing waits a bit after damage before it lets you heal yourself
        if (victim instanceof EntityPlayerMP && victim.isPotionActive(ModPotions.HEALING) && event.getAmount() > 0.0F) {
            HealingEffect.onPlayerDamaged(victim.getUniqueID(), victim.world.getTotalWorldTime());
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
        if (Config.nullifyDisablesCasterHealing && entity instanceof EntityPlayer && NullifyEffect.isActive(entity.getUniqueID())) {
            event.setCanceled(true);
            return;
        }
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

    private static Item serumItem(String serum) {
        return serum.equals("compound_v") ? ModItems.COMPOUND_V : serum.equals("temp_v") ? ModItems.TEMP_V : ModItems.V1;
    }

    /** Adds one extra pool per serum to the vanilla chest tables; each pool is rolled once per chest. */
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String table = event.getName().toString();
        for (String location : Config.LOOT_LOCATIONS) {
            if (!table.equals("minecraft:chests/" + location)) {
                continue;
            }
            for (String serum : Config.SERUMS) {
                int percent = Config.lootChance(location, serum);
                if (percent <= 0) {
                    continue;
                }
                String name = CompoundVMod.MODID + "_" + location + "_" + serum;
                LootEntry[] entries = new LootEntry[] {
                        new LootEntryItem(serumItem(serum), 1, 0, new LootFunction[0], new LootCondition[0], name)};
                LootCondition[] chance = new LootCondition[] {new RandomChance(percent / 100.0F)};
                event.getTable().addPool(new LootPool(entries, chance, new RandomValueRange(1.0F), new RandomValueRange(0.0F), name));
            }
        }
    }

    /** Ocean monuments have no chests in 1.12.2, so their bosses carry the "water dungeon" loot. */
    @SubscribeEvent
    public static void onElderGuardianDrops(LivingDropsEvent event) {
        EntityLivingBase dead = event.getEntityLiving();
        if (dead.world.isRemote || !(dead instanceof EntityElderGuardian) || !event.isRecentlyHit()) {
            return;
        }
        for (String serum : Config.SERUMS) {
            int percent = Config.lootChance("elder_guardian", serum);
            if (percent <= 0) {
                continue;
            }
            percent = Math.min(100, percent + 3 * event.getLootingLevel());
            if (dead.world.rand.nextInt(100) < percent) {
                event.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5D, dead.posZ, new ItemStack(serumItem(serum))));
            }
        }
    }

    // ================================================================== stage 3 additions

    public static final String CHARGED_PROJECTILE_TAG = "compound_v_charged_power";
    private static final Set<UUID> chargedProjectiles = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, NBTTagList> savedPowers = new ConcurrentHashMap<UUID, NBTTagList>();
    private static final Set<UUID> hadVirusOnDeath = ConcurrentHashMap.newKeySet();

    // ---- fire immunity / fireball griefing (Pyrokinesis) ----

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (event.getSource().isFireDamage() && PyrokinesisEffect.hasFireImmunity(victim)) {
            event.setCanceled(true);
            victim.extinguish();
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity e = event.getEntity();
        if (!Config.pyroFireballBreaksBlocks && e instanceof EntityLivingBase
                && PyrokinesisEffect.hasFireImmunity((EntityLivingBase) e)) {
            event.setResult(Event.Result.DENY);
        }
    }

    // ---- projectiles: reflect (Projectile Immunity), homing stop (Aimlock), charged explosion (Atom Charging) ----

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Entity projectile = event.getEntity();
        if (projectile.world.isRemote) {
            return;
        }
        RayTraceResult hit = event.getRayTraceResult();
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            AimlockEffect.stopHoming(projectile.getUniqueID());
        }
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit instanceof EntityLivingBase) {
            EntityLivingBase hitEntity = (EntityLivingBase) hit.entityHit;
            if (has(hitEntity, ModPotions.PROJECTILE_IMMUNITY)) {
                event.setCanceled(true);
                Vec3d motion = new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ);
                double speed = motion.lengthVector();
                if (speed < 0.01D) {
                    speed = 1.0D;
                }
                Vec3d reflectDir;
                Entity owner = PowerUtil.getProjectileOwner(projectile);
                if (owner != null && owner.isEntityAlive()) {
                    reflectDir = new Vec3d(owner.posX, owner.posY + owner.getEyeHeight(), owner.posZ)
                            .subtract(new Vec3d(projectile.posX, projectile.posY, projectile.posZ)).normalize();
                } else {
                    reflectDir = motion.normalize().scale(-1.0D);
                }
                projectile.motionX = reflectDir.x * speed;
                projectile.motionY = reflectDir.y * speed;
                projectile.motionZ = reflectDir.z * speed;
                if (projectile instanceof EntityFireball) {
                    EntityFireball fireball = (EntityFireball) projectile;
                    fireball.accelerationX = reflectDir.x * 0.1D;
                    fireball.accelerationY = reflectDir.y * 0.1D;
                    fireball.accelerationZ = reflectDir.z * 0.1D;
                    fireball.shootingEntity = hitEntity;
                }
                projectile.velocityChanged = true;
                AimlockEffect.stopHoming(projectile.getUniqueID());
                if (projectile instanceof EntityArrow) {
                    projectile.setNoGravity(false);
                }
                PowerUtil.particles(projectile.world, EnumParticleTypes.EXPLOSION_NORMAL, projectile.posX, projectile.posY, projectile.posZ, 8, 0.2D, 0.2D, 0.2D, 0.1D);
                PowerUtil.particles(projectile.world, EnumParticleTypes.CRIT_MAGIC, projectile.posX, projectile.posY, projectile.posZ, 5, 0.15D, 0.15D, 0.15D, 0.05D);
                PowerUtil.sound(projectile.world, projectile, SoundEvents.ENTITY_ITEM_BREAK, 0.8F, 1.5F);
                return;
            }
        }
        NBTTagCompound data = projectile.getEntityData();
        if (data.hasKey(CHARGED_PROJECTILE_TAG)) {
            float power = data.getFloat(CHARGED_PROJECTILE_TAG);
            data.removeTag(CHARGED_PROJECTILE_TAG);
            chargedProjectiles.remove(projectile.getUniqueID());
            Entity owner = PowerUtil.getProjectileOwner(projectile);
            boolean griefing = projectile.world.getGameRules().getBoolean("mobGriefing");
            projectile.world.newExplosion(owner, projectile.posX, projectile.posY, projectile.posZ, power, false, griefing);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        if (event.getWorld().isRemote || !PowerUtil.isProjectile(e)) {
            return;
        }
        Entity owner = PowerUtil.getProjectileOwner(e);
        if (owner instanceof EntityLivingBase && has((EntityLivingBase) owner, ModPotions.CHARGING)) {
            PotionEffect charging = ((EntityLivingBase) owner).getActivePotionEffect(ModPotions.CHARGING);
            if (charging != null) {
                e.getEntityData().setFloat(CHARGED_PROJECTILE_TAG, (charging.getAmplifier() + 1) * 1.5F);
                chargedProjectiles.add(e.getUniqueID());
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || !(event.world instanceof WorldServer)) {
            return;
        }
        WorldServer world = (WorldServer) event.world;
        AimlockEffect.tickHomingProjectiles(world);
        if (!chargedProjectiles.isEmpty() && world.getTotalWorldTime() % 2L == 0L) {
            for (UUID id : new ArrayList<UUID>(chargedProjectiles)) {
                Entity p = world.getEntityFromUuid(id);
                if (p == null) {
                    continue;
                }
                if (!p.isEntityAlive()) {
                    chargedProjectiles.remove(id);
                    continue;
                }
                PowerUtil.particles(world, EnumParticleTypes.CRIT_MAGIC, p.posX, p.posY, p.posZ, 2, 0.05D, 0.05D, 0.05D, 0.01D);
            }
        }
    }

    // ---- death, respawn, login ----

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase dead = event.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        // a dead player's powers must stop right now (the body stays around until the respawn button is pressed)
        for (PotionEffect inst : new ArrayList<PotionEffect>(dead.getActivePotionEffects())) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                ((CompoundVEffect) inst.getPotion()).onSuppressed(dead, inst.getAmplifier());
            }
        }
        if (dead.isPotionActive(ModPotions.CHARGING)) {
            PotionEffect charging = dead.getActivePotionEffect(ModPotions.CHARGING);
            float power = (charging == null ? 1 : charging.getAmplifier() + 1) * 1.5F;
            dead.world.newExplosion(dead, dead.posX, dead.posY, dead.posZ, power, false,
                    dead.world.getGameRules().getBoolean("mobGriefing"));
        }
        if (!(dead instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) dead;
        if (!Config.persistPowersOnDeath) {
            ExclusivePowers.releaseAll(player);
            return;
        }
        NBTTagList saved = new NBTTagList();
        for (PotionEffect inst : player.getActivePotionEffects()) {
            if (inst.getPotion() instanceof CompoundVEffect
                    && (!(inst.getPotion() instanceof BadCompoundVEffect) || Config.persistFailureEffectsOnDeath)) {
                saved.appendTag(inst.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            }
        }
        if (saved.tagCount() > 0) {
            savedPowers.put(player.getUniqueID(), saved);
        }
        if (CompoundVEffect.hasVirus(player)) {
            hadVirusOnDeath.add(player.getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || event.player.world.isRemote) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        UUID uuid = player.getUniqueID();
        NBTTagList saved = savedPowers.remove(uuid);
        boolean virus = hadVirusOnDeath.remove(uuid);
        if (saved == null) {
            return;
        }
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>();
        for (int i = 0; i < saved.tagCount(); i++) {
            entries.add(saved.getCompoundTagAt(i));
        }
        if (virus && Config.virusRemovesPowerOnDeath) {
            List<NBTTagCompound> real = new ArrayList<NBTTagCompound>();
            for (NBTTagCompound tag : entries) {
                PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(tag);
                if (effect != null && !(effect.getPotion() instanceof BadCompoundVEffect)) {
                    real.add(tag);
                }
            }
            if (!real.isEmpty()) {
                entries.remove(real.get(player.getRNG().nextInt(real.size())));
            }
        }
        for (NBTTagCompound tag : entries) {
            PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(tag);
            if (effect != null) {
                player.addPotionEffect(effect);
            }
        }
    }

    @SubscribeEvent
    public static void onClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            NBTTagCompound old = event.getOriginal().getEntityData();
            if (old.hasKey("compound_v_chestblast_color")) {
                event.getEntityPlayer().getEntityData().setInteger("compound_v_chestblast_color", old.getInteger("compound_v_chestblast_color"));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ExclusivePowers.reconcile((EntityPlayerMP) event.player);
        }
    }

    // ---- exclusive power bookkeeping: claim when a power is added, release when it goes away ----

    @SubscribeEvent
    public static void onPotionAdded(PotionEvent.PotionAddedEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP && event.getPotionEffect().getPotion() instanceof CompoundVEffect) {
            ExclusivePowers.claim((EntityPlayerMP) event.getEntityLiving(), event.getPotionEffect().getPotion());
        }
    }

    @SubscribeEvent
    public static void onPotionExpired(PotionEvent.PotionExpiryEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP && event.getPotionEffect() != null
                && event.getPotionEffect().getPotion() instanceof CompoundVEffect) {
            ExclusivePowers.release((EntityPlayerMP) event.getEntityLiving(), event.getPotionEffect().getPotion());
        }
    }

    @SubscribeEvent
    public static void onPotionRemoved(PotionEvent.PotionRemoveEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP && event.getPotion() instanceof CompoundVEffect) {
            ExclusivePowers.release((EntityPlayerMP) event.getEntityLiving(), event.getPotion());
        }
    }

    // ---- Luck: extra drops while mining ----

    @SubscribeEvent
    public static void onHarvestDrops(BlockEvent.HarvestDropsEvent event) {
        EntityPlayer player = event.getHarvester();
        if (!Config.luckDropBonus || player == null || event.getWorld().isRemote || event.isSilkTouching()
                || event.getFortuneLevel() > 0 || CompoundVEffect.arePowersSuppressed(player)) {
            return;
        }
        int luck = LuckEffect.getLuckLevel(player);
        if (luck <= 0) {
            return;
        }
        Item blockItem = Item.getItemFromBlock(event.getState().getBlock());
        List<ItemStack> bonus = new ArrayList<ItemStack>();
        for (ItemStack stack : event.getDrops()) {
            if (stack.isEmpty() || stack.getItem() == blockItem) {
                continue;
            }
            int bonusCount = player.getRNG().nextInt(luck + 1);
            if (bonusCount > 0) {
                ItemStack extra = stack.copy();
                extra.setCount(bonusCount);
                bonus.add(extra);
            }
        }
        event.getDrops().addAll(bonus);
    }

    // ---- switched-off powers must not leave things behind (virus, nullification, radiation) ----

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || entity.ticksExisted % 5 != 0 || entity.getActivePotionEffects().isEmpty()) {
            return;
        }
        for (PotionEffect inst : new ArrayList<PotionEffect>(entity.getActivePotionEffects())) {
            if (inst.getPotion() instanceof CompoundVEffect) {
                CompoundVEffect power = (CompoundVEffect) inst.getPotion();
                if (CompoundVEffect.arePowersSuppressed(entity, power)) {
                    power.onSuppressed(entity, inst.getAmplifier());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!entity.world.isRemote && entity.isPotionActive(ModPotions.LEAP) && !CompoundVEffect.arePowersSuppressed(entity, ModPotions.LEAP)) {
            LeapEffect.onLand(entity, event.getDistance());
        }
    }
}
