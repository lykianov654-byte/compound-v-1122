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
    /**
     * An effect with more than this many ticks left counts as permanent. It is low enough that the longest
     * /effect command (1 000 000 seconds = 20 000 000 ticks) also counts as permanent for the serums.
     */
    public static final int PERMANENT_THRESHOLD = 10000000;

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

    // ---- powers added in stage 3 ----
    public static final CompoundVEffect LEAP = new LeapEffect();
    public static final CompoundVEffect HEALING = new HealingEffect();
    public static final CompoundVEffect RADIOACTIVE = new RadioactiveEffect();
    public static final CompoundVEffect EXPLOSIVE = new ExplosiveEffect();
    public static final CompoundVEffect NULLIFY = new NullifyEffect();
    public static final CompoundVEffect MIMIC = new MimicEffect();
    public static final CompoundVEffect MIND_CONTROL = new MindControlEffect();
    public static final CompoundVEffect POWER_ABSORPTION = new PowerAbsorptionEffect();
    public static final CompoundVEffect AIMLOCK = new AimlockEffect();
    public static final CompoundVEffect ATOM_CHARGING = new AtomChargingEffect();
    public static final CompoundVEffect SONIC_SCREAM = new SonicScreamEffect();
    public static final CompoundVEffect HEAD_POP = new HeadPopEffect();
    public static final CompoundVEffect PETRIFYING_GAZE = new PetrifyingGazeEffect();
    public static final CompoundVEffect PYROKINESIS = new PyrokinesisEffect();
    public static final CompoundVEffect TELEKINESIS = new TelekinesisEffect();
    public static final CompoundVEffect CHEST_BLAST = new ChestBlastEffect();

    // ---- helper effects (not powers) ----
    public static final StatusEffect NULLIFIED = new StatusEffect("nullified", true, 0x555555);
    public static final StatusEffect VIRUS = new StatusEffect("virus", true, 0x3CB043);
    public static final StatusEffect CHARGING = new StatusEffect("charging", false, 1333402);
    public static final IrradiatedEffect IRRADIATED = new IrradiatedEffect();

    // ---- failure effects ----
    public static final CompoundVEffect SLOWNESS = new SlowEffect();
    public static final CompoundVEffect FLOATING = new FloatingEffect();
    public static final CompoundVEffect BLINDNESS = new BlindnessEffect();
    public static final CompoundVEffect WITHER = new WitherEffect();
    public static final CompoundVEffect UNCONTROLLED_TELEPORT = new UncontrolledTeleportEffect();
    public static final CompoundVEffect MAGNETISM = new MagnetismEffect();
    public static final CompoundVEffect UNCONTROLLED_HEAD_POP = new UncontrolledHeadPopEffect();
    public static final CompoundVEffect UNCONTROLLED_EXPLOSION = new UncontrolledExplosionEffect();
    public static final CompoundVEffect RADIOACTIVE_DECAY = new RadioactiveDecayEffect();

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        event.getRegistry().registerAll(
                GENERIC, SPEEDSTER, TELEPORT, LIFESTEAL, INVISIBILITY, NIGHT_VISION, LEVITATION, INVINCIBLE,
                CREATIVE_FLIGHT, ENHANCED_REGEN, INSTAKILL, BERSERKER, PROJECTILE_IMMUNITY, LUCK,
                LEAP, HEALING, RADIOACTIVE, EXPLOSIVE, NULLIFY, MIMIC, MIND_CONTROL, POWER_ABSORPTION, AIMLOCK,
                ATOM_CHARGING, SONIC_SCREAM, HEAD_POP, PETRIFYING_GAZE, PYROKINESIS, TELEKINESIS, CHEST_BLAST,
                SLOWNESS, FLOATING, BLINDNESS, WITHER,
                UNCONTROLLED_TELEPORT, MAGNETISM, UNCONTROLLED_HEAD_POP, UNCONTROLLED_EXPLOSION, RADIOACTIVE_DECAY,
                NULLIFIED, VIRUS, CHARGING, IRRADIATED);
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

        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(LEAP, 1), Config.regularWeight("leap"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(HEALING, 1), Config.regularWeight("healing"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(RADIOACTIVE, 1), Config.regularWeight("radioactive"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(EXPLOSIVE, 1), Config.regularWeight("explosive"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(NULLIFY, 1), Config.regularWeight("nullify"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(MIMIC, 1), Config.regularWeight("mimic"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(MIND_CONTROL, 1), Config.regularWeight("mind_control"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(POWER_ABSORPTION, 1), Config.regularWeight("power_absorption"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(AIMLOCK, 1), Config.regularWeight("aimlock"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(ATOM_CHARGING, 3), Config.regularWeight("atom_charging"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(SONIC_SCREAM, 1), Config.regularWeight("sonic_scream"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(HEAD_POP, 3), Config.regularWeight("head_pop"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(PETRIFYING_GAZE, 1), Config.regularWeight("petrifying_gaze"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(PYROKINESIS, 1), Config.regularWeight("pyrokinesis"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(TELEKINESIS, 1), Config.regularWeight("telekinesis"));
        CompoundVEffectMatrix.addEffect(new CompoundVEffectGiver(CHEST_BLAST, 1), Config.regularWeight("chest_blast"));

        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(UNCONTROLLED_TELEPORT, 1), Config.failureWeight("uncontrolledTeleport"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(MAGNETISM, 1), Config.failureWeight("magnetism"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(UNCONTROLLED_HEAD_POP, 1), Config.failureWeight("uncontrolledHeadPop"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(UNCONTROLLED_EXPLOSION, 1), Config.failureWeight("uncontrolledExplosion"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(RADIOACTIVE_DECAY, 1), Config.failureWeight("radioactiveDecay"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(SLOWNESS, 2), Config.failureWeight("slowness"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(FLOATING, 1), Config.failureWeight("floating"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(BLINDNESS, 1), Config.failureWeight("blindness"));
        CompoundVEffectMatrix.addFailureEffect(new CompoundVEffectGiver(WITHER, 1), Config.failureWeight("wither"));

        addV1(SPEEDSTER, 5, "speedster");
        addV1(CREATIVE_FLIGHT, 1, "creative_flight");
        addV1(INSTAKILL, 1, "instakill");
        addV1(INVINCIBLE, 1, "invincible");
        addV1(CHEST_BLAST, 1, "chest_blast");
        addV1(HEAD_POP, 3, "head_pop");
        addV1(MIND_CONTROL, 1, "mind_control");
        addV1(NULLIFY, 1, "nullify");
        addV1(LEAP, 1, "leap");
        addV1(PYROKINESIS, 1, "pyrokinesis");
        addV1(TELEKINESIS, 1, "telekinesis");
        addV1(AIMLOCK, 1, "aimlock");
        addV1(ATOM_CHARGING, 3, "atom_charging");
        addV1(EXPLOSIVE, 1, "explosive");
        addV1(HEALING, 1, "healing");
        addV1(MIMIC, 1, "mimic");
        addV1(PETRIFYING_GAZE, 1, "petrifying_gaze");
        addV1(POWER_ABSORPTION, 1, "power_absorption");
        addV1(SONIC_SCREAM, 1, "sonic_scream");
    }

    private static void addV1(CompoundVEffect power, int levels, String key) {
        int weight = Config.v1Weight(key);
        if (weight > 0) {
            CompoundVEffectMatrix.addV1Effect(new CompoundVEffectGiver(power, levels), weight);
        }
    }
}
