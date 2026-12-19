package blueduck.compound_v.registry;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.*;
import blueduck.compound_v.effect.negative.*;
import blueduck.compound_v.util.CompoundVEffectGiver;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = CompoundVMod.MODID)
public class ModPotions {
    /** Powers are potion effects with this "infinite" duration (1.12.2 has no infinite effects). */
    public static final int PERMANENT_DURATION = Integer.MAX_VALUE;
    /** An effect with more than this many ticks left counts as permanent (about 600 days of play are needed to drop below). */
    public static final int PERMANENT_THRESHOLD = 1000000000;

    // ---- powers ----
    public static final CompoundVEffect GENERIC = new GenericEffect();
    public static final CompoundVEffect SPEEDSTER = new SpeedsterEffect();
    public static final CompoundVEffect TELEPORT = new TeleportEffect();
    public static final CompoundVEffect LIFESTEAL = new LifestealEffect();
    public static final CompoundVEffect INVISIBILITY = new InvisibilityEffect();
    public static final CompoundVEffect NIGHT_VISION = new NightVisionEffect();
    public static final CompoundVEffect LEVITATION = new LevitationEffect();
    public static final CompoundVEffect INVINCIBLE = new CompoundVEffect("invincible");
    public static final CompoundVEffect CREATIVE_FLIGHT = new CreativeFlightEffect();
    public static final CompoundVEffect ENHANCED_REGEN = new EnhancedRegenEffect();
    public static final CompoundVEffect INSTAKILL = new CompoundVEffect("instakill");
    public static final CompoundVEffect BERSERKER = new BerserkerEffect();
    public static final CompoundVEffect PROJECTILE_IMMUNITY = new CompoundVEffect("projectile_immunity");
    public static final CompoundVEffect LUCK = new LuckEffect();

    // ---- failure effects ----
    public static final CompoundVEffect SLOWNESS = new SlowEffect();
    public static final CompoundVEffect FLOATING = new FloatingEffect();
    public static final CompoundVEffect BLINDNESS = new BlindnessEffect();
    public static final CompoundVEffect WITHER = new WitherEffect();

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        event.getRegistry().registerAll(
                GENERIC, SPEEDSTER, TELEPORT, LIFESTEAL, INVISIBILITY, NIGHT_VISION, LEVITATION, INVINCIBLE,
                CREATIVE_FLIGHT, ENHANCED_REGEN, INSTAKILL, BERSERKER, PROJECTILE_IMMUNITY, LUCK,
                SLOWNESS, FLOATING, BLINDNESS, WITHER);
    }

    public static boolean isPermanent(PotionEffect effect) {
        return effect.getDuration() > PERMANENT_THRESHOLD;
    }

    /** Builds the weighted pools from the config. Called in init, after the potions are registered. */
    public static void setupMatrices() {
        CompoundVEffectMatrix.clear();
        int lifestealLevels = Math.max(1, Config.lifestealLevelFractions.length);

        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(GENERIC, 3), Config.regularWeight("generic"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(SPEEDSTER, 5), Config.regularWeight("speedster"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(TELEPORT, 1), Config.regularWeight("teleportation"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(LIFESTEAL, lifestealLevels), Config.regularWeight("lifesteal"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(INVISIBILITY, 1), Config.regularWeight("invisibility"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(NIGHT_VISION, 1), Config.regularWeight("night_vision"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(LEVITATION, 1), Config.regularWeight("levitation"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(INVINCIBLE, 1), Config.regularWeight("invincible"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(CREATIVE_FLIGHT, 1), Config.regularWeight("creative_flight"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(ENHANCED_REGEN, 1), Config.regularWeight("enhanced_regen"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(INSTAKILL, 1), Config.regularWeight("instakill"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(BERSERKER, 1), Config.regularWeight("berserker"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(PROJECTILE_IMMUNITY, 1), Config.regularWeight("projectile_immunity"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(LUCK, 3), Config.regularWeight("luck"));

        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(SLOWNESS, 2), Config.failureWeight("slowness"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(FLOATING, 1), Config.failureWeight("floating"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(BLINDNESS, 1), Config.failureWeight("blindness"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(WITHER, 1), Config.failureWeight("wither"));

        if (Config.v1Weight("speedster") > 0) {
            CompoundVEffectMatrix.addV1Effect(new CompoundVEffectGiver(SPEEDSTER, 5), Config.v1Weight("speedster"));
        }
        if (Config.v1Weight("creative_flight") > 0) {
            CompoundVEffectMatrix.addV1Effect(new CompoundVEffectGiver(CREATIVE_FLIGHT, 1), Config.v1Weight("creative_flight"));
        }
        if (Config.v1Weight("instakill") > 0) {
            CompoundVEffectMatrix.addV1Effect(new CompoundVEffectGiver(INSTAKILL, 1), Config.v1Weight("instakill"));
        }
        if (Config.v1Weight("invincible") > 0) {
            CompoundVEffectMatrix.addV1Effect(new CompoundVEffectGiver(INVINCIBLE, 1), Config.v1Weight("invincible"));
        }
    }
}
