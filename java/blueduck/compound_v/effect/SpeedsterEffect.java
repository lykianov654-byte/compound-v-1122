package blueduck.compound_v.effect;

import blueduck.compound_v.Config;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.WorldServer;

import java.util.List;

public class SpeedsterEffect extends LevelTierEffect {
    /** 0.6 vanilla + 0.6 bonus: lets a speedster run up full blocks. */
    public static final float STEP_HEIGHT = 1.2F;
    public static final float DEFAULT_STEP_HEIGHT = 0.6F;

    public SpeedsterEffect() {
        super("speedster");
    }

    @Override
    public void tick(EntityLivingBase entity, int amplifier) {
        boolean active = entity.isPotionActive(MobEffects.SPEED) && entity.isPotionActive(MobEffects.HASTE);
        if (!active && entity instanceof EntityPlayer) {
            return; // players toggle the speed with the power key; mobs are always fast
        }
        if (arePowersSuppressed(entity)) {
            return;
        }
        entity.addPotionEffect(new PotionEffect(MobEffects.SPEED, 200, 2 + amplifier * Config.speedsterSpeedLevelsPerAmp, false, false));
        entity.addPotionEffect(new PotionEffect(MobEffects.HASTE, 200, 1 + amplifier, false, false));

        if (entity instanceof EntityPlayer) {
            entity.stepHeight = STEP_HEIGHT;
        }

        if (entity.world instanceof WorldServer && entity instanceof EntityPlayer) {
            WorldServer ws = (WorldServer) entity.world;
            double speed = Math.sqrt(entity.motionX * entity.motionX + entity.motionZ * entity.motionZ);
            if (speed > 0.1D) {
                ws.spawnParticle(EnumParticleTypes.CRIT_MAGIC, entity.posX, entity.posY + 0.5D, entity.posZ,
                        (int) (3.0D + speed * 5.0D), 0.3D, 0.5D, 0.3D, 0.05D);
                ws.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, entity.posX, entity.posY + 0.8D, entity.posZ,
                        (int) (2.0D + speed * 4.0D), 0.4D, 0.6D, 0.4D, 0.02D);
            }
        }

        if (Config.speedsterMobAttack && amplifier > 1 && entity.isSprinting()) {
            this.sprintDamage(entity, amplifier);
        }
    }

    private void sprintDamage(EntityLivingBase entity, int amplifier) {
        List<EntityLivingBase> nearby = entity.world.getEntitiesWithinAABB(EntityLivingBase.class,
                entity.getEntityBoundingBox().grow(0.6D));
        for (EntityLivingBase target : nearby) {
            if (target == entity || !target.isEntityAlive()) {
                continue;
            }
            float damage = (float) (Config.speedsterSprintDamage + Config.speedsterSprintDamagePerAmp * (amplifier - 1));
            if (target instanceof EntityPlayer) {
                damage *= (float) Config.speedsterPlayerDamageMult;
            }
            target.hurtResistantTime = 0;
            // mob-type damage on purpose: it is not multiplied by the attacker's melee strength
            target.attackEntityFrom(DamageSource.causeMobDamage(entity), damage);
            if (entity.world instanceof WorldServer) {
                ((WorldServer) entity.world).spawnParticle(EnumParticleTypes.CRIT, target.posX,
                        target.posY + target.height / 2.0D, target.posZ, 8, 0.3D, 0.3D, 0.3D, 0.1D);
            }
        }
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
        if (player.isPotionActive(MobEffects.SPEED) && player.isPotionActive(MobEffects.HASTE)) {
            player.removePotionEffect(MobEffects.SPEED);
            player.removePotionEffect(MobEffects.HASTE);
            player.stepHeight = DEFAULT_STEP_HEIGHT;
        } else {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 200, amplifier * Config.speedsterSpeedLevelsPerAmp, false, false));
            player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 200, amplifier, false, false));
            WorldServer ws = player.getServerWorld();
            ws.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, player.posX, player.posY + 1.0D, player.posZ,
                    20, 0.5D, 1.0D, 0.5D, 0.15D);
            ws.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_LIGHTNING_THUNDER,
                    SoundCategory.PLAYERS, 0.3F, 1.5F);
        }
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int k = 20 >> amplifier;
        return k > 0 ? duration % k == 0 : true;
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, map, amplifier);
        if (entity instanceof EntityPlayer) {
            entity.stepHeight = DEFAULT_STEP_HEIGHT;
        }
    }

    @Override
    public void onSuppressed(EntityLivingBase entity, int amplifier) {
        entity.removePotionEffect(MobEffects.SPEED);
        entity.removePotionEffect(MobEffects.HASTE);
        if (entity instanceof EntityPlayer) {
            entity.stepHeight = DEFAULT_STEP_HEIGHT;
        }
    }
}
