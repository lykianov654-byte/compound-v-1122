// VERSION MARK: Config.java 3.4 - if you can read this on the first line, this is the new file
package blueduck.compound_v;

import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Trimmed config: only the options of the powers that are already ported.
 * Option names and defaults follow the original 1.20.1 mod.
 */
public class Config {
    // ---- items ----
    public static int tempVDuration = 24000;
    public static double badOutcomeChance = 0.1;
    public static boolean levelUpOnDrink = true;
    public static double tempVBadOutcomeChance = 0.0;
    public static boolean enableMultiPowers = false;
    public static int multiPowerMaxCount = 2;
    public static boolean tempVEnableMultiPowers = false;
    public static int tempVMultiPowerMaxCount = 2;
    public static boolean v1LevelUpMaxed = false;

    // ---- mobs that carry powers (via commands / other mods) ----
    public static double mobDamageReduction = 1.0;
    public static double friendlyMobDamageReduction = 0.5;
    public static double mobStrengthMultiplier = 1.0;
    public static double friendlyMobStrengthMultiplier = 1.75;
    public static double mobKnockbackReduction = 1.0;
    public static double friendlyMobKnockbackReduction = 0.5;

    // ---- individual powers ----
    public static int speedsterSpeedLevelsPerAmp = 2;
    public static boolean speedsterMobAttack = true;
    public static double speedsterSprintDamage = 2.0;
    public static double speedsterSprintDamagePerAmp = 1.5;
    public static double speedsterPlayerDamageMult = 0.5;
    public static int teleportCooldown = 0;
    public static int teleportRange = 36;
    public static double[] lifestealLevelFractions = new double[] {0.2, 0.4, 0.6};
    public static boolean lifestealBlocksAllHealing = false;
    public static int witherAmplifier = 3;

    // ---- loot (chance in percent, per chest / per kill; 0 = off) ----
    public static final String[] SERUMS = {"compound_v", "temp_v", "v1"};
    /** Vanilla 1.12.2 chest tables (minecraft:chests/NAME) that can contain serums. */
    public static final String[] LOOT_LOCATIONS = {
            "end_city_treasure", "woodland_mansion", "nether_bridge", "simple_dungeon", "stronghold_corridor",
            "stronghold_crossing", "stronghold_library", "abandoned_mineshaft", "desert_pyramid", "jungle_temple",
            "igloo_chest", "village_blacksmith", "spawn_bonus_chest"
    };
    // default chance in percent for {compound_v, temp_v, v1}, same order as LOOT_LOCATIONS
    private static final int[][] LOOT_DEFAULTS = {
            {4, 11, 5},   // end_city_treasure
            {3, 9, 3},    // woodland_mansion
            {4, 8, 2},    // nether_bridge (Nether fortress)
            {0, 12, 0},   // simple_dungeon (dungeon with a spawner)
            {2, 8, 1},    // stronghold_corridor
            {2, 10, 1},   // stronghold_crossing
            {2, 12, 1},   // stronghold_library
            {1, 6, 0},    // abandoned_mineshaft
            {2, 8, 1},    // desert_pyramid
            {2, 8, 1},    // jungle_temple
            {3, 10, 0},   // igloo_chest
            {0, 1, 0},    // village_blacksmith (the only village chest)
            {0, 1, 0}     // spawn_bonus_chest (starting chest)
    };
    private static final int[] ELDER_GUARDIAN_DEFAULTS = {15, 40, 5};
    private static final Map<String, Integer> lootChances = new HashMap<String, Integer>();

    // ---- systems: death, exclusivity, nullify, virus, irradiation ----
    public static boolean persistPowersOnDeath = false;
    public static boolean persistFailureEffectsOnDeath = false;
    public static boolean exclusivePowers = false;
    public static int powerClaimExpiryDays = -1;
    public static String exclusiveFallbackMode = "POWER";
    public static String exclusiveFallbackPower = "generic";
    public static boolean powerCapBlocksUpgrades = true;
    public static boolean nullifyKeepsCombatBuffs = false;
    public static boolean nullifyDisablesCasterHealing = false;
    public static double nullifyRadius = 10.0;
    public static boolean virusDisablesPlayerPowers = true;
    public static boolean virusDisablesMobPowers = true;
    public static boolean virusRemovesPowerOnDeath = true;
    public static boolean irradiationWeakensSupes = false;
    public static int irradiationWeakenMinLevel = 1;
    public static boolean luckDropBonus = true;
    private static final Set<String> nullifyKept = new HashSet<String>();
    private static final Set<String> irradiationImmune = new HashSet<String>();
    private static final Map<String, Integer> powerCaps = new HashMap<String, Integer>();

    // ---- HUD (client) ----
    public static boolean hudVisible = true;
    public static String hudCorner = "TOP_LEFT";
    public static double hudScale = 1.0;
    private static Configuration hudConfig;

    // ---- new powers ----
    public static int mimicDuration = 600;
    public static double aimlockHomingStrength = 0.25;
    public static double aimlockRange = 96.0;
    public static double chestBlastBeamDamage = 3.0;
    public static double chestBlastBlockBreakChance = 0.0;
    public static boolean chestBlastBlockBreakDrops = false;
    public static boolean chestBlastBlockedByWalls = true;
    public static double chestBlastBurstDamage = 8.0;
    public static int chestBlastChargeTime = 200;
    public static int chestBlastCooldown = 1200;
    public static int chestBlastDuration = 80;
    public static boolean chestBlastNovaBreaksBlocks = true;
    public static int chestBlastNovaChargeTime = 200;
    public static double chestBlastNovaDamage = 15.0;
    public static boolean chestBlastNovaEnabled = true;
    public static double chestBlastNovaKnockback = 2.5;
    public static double chestBlastNovaPower = 10.0;
    public static double chestBlastNovaRadius = 8.0;
    public static int chestBlastRange = 32;
    public static boolean chestBlastShieldBlocksStrip = true;
    public static boolean chestBlastStripsInvincible = true;
    public static boolean chestBlastStripsPowers = true;
    public static double explosiveBlastRadius = 4.0;
    public static int explosiveCooldown = 600;
    public static boolean explosivePlayerBlockDamage = true;
    public static int healingSelfDelayTicks = 50;
    public static double healingSelfPerTick = 0.2;
    public static boolean petrifyingGazeAffectsPlayers = true;
    public static double petrifyingGazeRange = 40.0;
    public static double powerplexDischargeDamage = 2.0;
    public static double powerplexDischargeRadius = 5.0;
    public static int powerplexDischargeTickRate = 4;
    public static double powerplexFocusDamage = 8.0;
    public static double powerplexFocusRange = 12.0;
    public static boolean pyroChargeEnabled = true;
    public static int pyroChargeRegenTicks = 40;
    public static int pyroFlameWaveCooldown = 50;
    public static double pyroFlameWaveDamage = 8.0;
    public static int pyroFlameWaveFireSeconds = 6;
    public static double pyroFlameWaveRadius = 6.0;
    public static int pyroMaxChargeTime = 40;
    public static int pyroMaxCharges = 3;
    public static double pyroMaxExplosion = 4.0;
    public static double pyroMaxSpeed = 2.5;
    public static double pyroMinExplosion = 1.0;
    public static double pyroMinSpeed = 1.2;
    public static boolean pyroFireballBreaksBlocks = true;
    public static int sonicScreamCooldownTicks = 300;
    public static double sonicScreamDamage = 10.0;
    public static double sonicScreamPlayerDamageMult = 0.5;
    public static boolean telekinesisGrabsPlayers = true;
    public static double telekinesisHoldDistance = 4.0;
    public static double telekinesisHoldStrength = 0.4;
    public static double telekinesisLaunchDamage = 4.0;
    public static double telekinesisLaunchForce = 2.5;
    public static double telekinesisLaunchRange = 5.0;
    public static double telekinesisRange = 48.0;
    public static double telekinesisScrollMaxDistance = 32.0;
    public static double telekinesisScrollMinDistance = 2.0;
    public static boolean uncontrolledExplosionBreaksBlocks = true;
    public static double uncontrolledExplosionPower = 6.0;
    public static double uncontrolledTeleportChance = 0.015;
    public static int uncontrolledTeleportInterval = 80;

    /** Every power that can be capped / is listed in the config. */
    private static final String[] ALL_POWER_NAMES = {
            "generic", "speedster", "teleport", "lifesteal", "invisibility", "night_vision", "levitation", "invincible",
            "creative_flight", "enhanced_regen", "instakill", "berserker", "projectile_immunity", "luck",
            "leap", "healing", "radioactive", "explosive", "nullify", "mimic", "mind_control", "power_absorption",
            "aimlock", "atom_charging", "sonic_scream", "head_pop", "petrifying_gaze", "pyrokinesis", "telekinesis", "chest_blast"
    };

    // ---- weights ----
    private static final Object[][] REGULAR_DEFAULTS = {
            {"generic", 5}, {"speedster", 5}, {"teleportation", 5}, {"lifesteal", 3},
            {"invisibility", 5}, {"night_vision", 5}, {"levitation", 5}, {"invincible", 1},
            {"creative_flight", 3}, {"enhanced_regen", 8}, {"instakill", 1}, {"berserker", 5},
            {"projectile_immunity", 5}, {"luck", 3},
            {"leap", 5}, {"healing", 3}, {"radioactive", 0}, {"explosive", 3}, {"nullify", 2}, {"mimic", 2},
            {"mind_control", 3}, {"power_absorption", 5}, {"aimlock", 2}, {"atom_charging", 5}, {"sonic_scream", 5},
            {"head_pop", 3}, {"petrifying_gaze", 2}, {"pyrokinesis", 2}, {"telekinesis", 2}, {"chest_blast", 0}
    };
    private static final Object[][] FAILURE_DEFAULTS = {
            {"slowness", 5}, {"floating", 5}, {"blindness", 5}, {"wither", 8},
            {"uncontrolledTeleport", 15}, {"magnetism", 5}, {"uncontrolledHeadPop", 6}, {"uncontrolledExplosion", 6},
            {"radioactiveDecay", 0}
    };
    private static final Object[][] V1_DEFAULTS = {
            {"speedster", 3}, {"creative_flight", 2}, {"instakill", 1}, {"invincible", 1},
            {"chest_blast", 1}, {"head_pop", 3}, {"mind_control", 2}, {"nullify", 0}, {"leap", 0}, {"pyrokinesis", 0},
            {"telekinesis", 0}, {"aimlock", 0}, {"atom_charging", 0}, {"explosive", 0}, {"healing", 0}, {"mimic", 0},
            {"petrifying_gaze", 0}, {"power_absorption", 0}, {"sonic_scream", 0}
    };
    private static final Object[][] TIER_DEFAULTS = {
            {"invincible", "S"}, {"instakill", "S"}, {"teleport", "B"}, {"lifesteal", "B"},
            {"berserker", "B"}, {"creative_flight", "C"}, {"enhanced_regen", "C"},
            {"night_vision", "C"}, {"invisibility", "C"}, {"luck", "D"}, {"levitation", "D"},
            {"projectile_immunity", "D"},
            {"chest_blast", "S"}, {"power_absorption", "A"}, {"nullify", "A"}, {"head_pop", "A"}, {"leap", "B"},
            {"aimlock", "B"}, {"pyrokinesis", "A"}, {"telekinesis", "B"}, {"healing", "B"}, {"explosive", "B"},
            {"petrifying_gaze", "B"}, {"mind_control", "B"}, {"mimic", "D"}, {"sonic_scream", "D"}, {"atom_charging", "D"},
            {"radioactive", "C"}
    };

    private static final Map<String, Integer> regularWeights = new LinkedHashMap<String, Integer>();
    private static final Map<String, Integer> failureWeights = new LinkedHashMap<String, Integer>();
    private static final Map<String, Integer> v1Weights = new LinkedHashMap<String, Integer>();
    private static final Map<String, String> tierNames = new LinkedHashMap<String, String>();
    private static final Map<Potion, CompoundVEffect.PowerTier> effectTierMap =
            new HashMap<Potion, CompoundVEffect.PowerTier>();
    private static CompoundVEffect.PowerTier defaultPowerTier = CompoundVEffect.PowerTier.C;

    // tier stats: damageReduction, perLevel, strength, perLevel, knockbackReduction, perLevel, knockbackDealt, perLevel
    private static final String[] TIER_IDS = {"SP", "S", "A", "B", "C", "D"};
    private static final String[] TIER_KEYS = {
            "damageReduction", "damageReductionPerLevel", "strengthMultiplier", "strengthPerLevel",
            "knockbackReduction", "knockbackPerLevel", "knockbackDealt", "knockbackDealtPerLevel"};
    private static final double[][] TIER_DEFAULT_STATS = {
            {0.15, -0.03, 3.0, 0.75, 0.15, -0.03, 2.5, 0.5},   // SP
            {0.30, -0.05, 2.0, 0.50, 0.30, -0.05, 2.0, 0.3},   // S
            {0.40, -0.04, 1.75, 0.35, 0.40, -0.04, 1.75, 0.2}, // A
            {0.50, -0.03, 1.5, 0.25, 0.50, -0.03, 1.5, 0.15},  // B
            {0.65, -0.02, 1.25, 0.15, 0.65, -0.02, 1.25, 0.1}, // C
            {0.80, -0.01, 1.1, 0.05, 0.80, -0.01, 1.1, 0.05}   // D
    };
    private static double[][] tierStats = new double[6][8];

    public static void load(File file) {
        Configuration cfg = new Configuration(file);
        try {
            cfg.load();

            String g = "general";
            tempVDuration = cfg.getInt("tempVDuration", g, 24000, 0, Integer.MAX_VALUE, "Duration (in ticks) of Temp V's effects");
            badOutcomeChance = d(cfg, g, "badReactionChance", 0.1, 0.0, 1.0, "Chance of getting a bad outcome when taking Compound V (0 = disabled)");
            levelUpOnDrink = cfg.getBoolean("levelUpOnDrink", g, true, "If true, drinking another permanent Compound V while already powered raises the level of your current effect(s) by 1, up to their max level.");
            tempVBadOutcomeChance = d(cfg, g, "tempVBadReactionChance", 0.0, 0.0, 1.0, "Chance of getting a bad outcome when taking Temp V (0 = disabled)");
            enableMultiPowers = cfg.getBoolean("enableMultiPowers", g, false, "Allow Compound V to grant multiple powers");
            multiPowerMaxCount = cfg.getInt("multiPowerMaxCount", g, 2, 1, 3, "Max number of powers granted by Compound V when multi powers are enabled");
            tempVEnableMultiPowers = cfg.getBoolean("tempVEnableMultiPowers", g, false, "Allow Temp V to grant multiple powers");
            tempVMultiPowerMaxCount = cfg.getInt("tempVMultiPowerMaxCount", g, 2, 1, 3, "Max number of powers granted by Temp V when multi powers are enabled");
            v1LevelUpMaxed = cfg.getBoolean("v1LevelUpMaxed", g, false, "If true, V1 raises an already-maxed power one level above its normal maximum");

            String m = "mobs";
            mobDamageReduction = d(cfg, m, "mobDamageReduction", 1.0, 0.0, 1.0, "Damage multiplier of damage taken by hostile mobs with Compound V");
            friendlyMobDamageReduction = d(cfg, m, "friendlyMobDamageReduction", 0.5, 0.0, 1.0, "Damage multiplier of damage taken by friendly mobs with Compound V");
            mobStrengthMultiplier = d(cfg, m, "mobStrengthMultiplier", 1.0, 0.0, Double.MAX_VALUE, "Damage multiplier of damage dealt by hostile mobs with Compound V");
            friendlyMobStrengthMultiplier = d(cfg, m, "friendlyMobStrengthMultiplier", 1.75, 0.0, Double.MAX_VALUE, "Damage multiplier of damage dealt by friendly mobs with Compound V");
            mobKnockbackReduction = d(cfg, m, "mobKnockbackReduction", 1.0, 0.0, 1.0, "Knockback multiplier for hostile mobs with Compound V");
            friendlyMobKnockbackReduction = d(cfg, m, "friendlyMobKnockbackReduction", 0.5, 0.0, 1.0, "Knockback multiplier for friendly mobs with Compound V");

            String p = "powers";
            speedsterSpeedLevelsPerAmp = cfg.getInt("speedsterSpeedLevelsPerAmp", p, 2, 0, 10, "Speed effect levels added per Speedster amplifier (base Speed III at amp 0)");
            speedsterMobAttack = cfg.getBoolean("speedster_speed_attack", p, true, "Whether Speedster powers allow you to damage mobs while sprinting");
            speedsterSprintDamage = d(cfg, p, "speedsterSprintDamage", 2.0, 0.0, 100.0, "Base contact damage dealt to nearby entities while sprinting (Speedster level > 1)");
            speedsterSprintDamagePerAmp = d(cfg, p, "speedsterSprintDamagePerAmp", 1.5, 0.0, 100.0, "Extra sprint contact damage per Speedster amplifier above 1");
            speedsterPlayerDamageMult = d(cfg, p, "speedsterPlayerDamageMult", 0.5, 0.0, 1.0, "Multiplier on Speedster sprint contact damage when the target is a player");
            teleportCooldown = cfg.getInt("teleportCooldown", p, 0, 0, Integer.MAX_VALUE, "Cooldown in ticks after teleporting (0 = none)");
            teleportRange = cfg.getInt("teleport_range", p, 36, 0, Integer.MAX_VALUE, "Maximum teleport distance in blocks");
            lifestealLevelFractions = cfg.get(p, "lifestealLevelFractions", new double[] {0.2, 0.4, 0.6},
                    "Fraction of melee damage healed at each Lifesteal level. The number of entries is the number of levels.").getDoubleList();
            if (lifestealLevelFractions == null || lifestealLevelFractions.length == 0) {
                lifestealLevelFractions = new double[] {0.2, 0.4, 0.6};
            }
            lifestealBlocksAllHealing = cfg.getBoolean("lifestealBlocksAllHealing", p, false, "If true, Lifesteal blocks ALL other healing. If false, only natural hunger-regen is blocked.");
            witherAmplifier = cfg.getInt("witherAmplifier", p, 3, 0, 10, "Wither level applied by the Wither failure effect");

            lootChances.clear();
            for (int i = 0; i < LOOT_LOCATIONS.length; i++) {
                for (int k = 0; k < SERUMS.length; k++) {
                    lootChances.put(LOOT_LOCATIONS[i] + "." + SERUMS[k], cfg.getInt(SERUMS[k], "loot." + LOOT_LOCATIONS[i],
                            LOOT_DEFAULTS[i][k], 0, 100,
                            "Chance (percent) that a chest of this kind contains this serum (rolled separately per serum, 0 = never)"));
                }
            }
            for (int k = 0; k < SERUMS.length; k++) {
                lootChances.put("elder_guardian." + SERUMS[k], cfg.getInt(SERUMS[k], "loot.elder_guardian",
                        ELDER_GUARDIAN_DEFAULTS[k], 0, 100,
                        "Chance (percent) that an Elder Guardian (ocean monument boss) drops this serum when killed by a player (+3% per Looting level)"));
            }

            regularWeights.clear();
            for (Object[] e : REGULAR_DEFAULTS) {
                regularWeights.put((String) e[0], cfg.getInt("regularWeight." + e[0], "weights", (Integer) e[1], 0, Integer.MAX_VALUE, "Weight of obtaining this power when taking Compound V"));
            }
            failureWeights.clear();
            for (Object[] e : FAILURE_DEFAULTS) {
                failureWeights.put((String) e[0], cfg.getInt("failureWeight." + e[0], "weights", (Integer) e[1], 0, Integer.MAX_VALUE, "Weight of this failure effect on a bad reaction"));
            }
            v1Weights.clear();
            for (Object[] e : V1_DEFAULTS) {
                v1Weights.put((String) e[0], cfg.getInt("v1Weight." + e[0], "weights", (Integer) e[1], 0, Integer.MAX_VALUE, "Weight of obtaining this power when taking V1"));
            }

            String[] tiers = {"SP", "S", "A", "B", "C", "D"};
            defaultPowerTier = parseTier(cfg.getString("defaultPowerTier", "tiers", "C", "Tier for powers with no tier of their own", tiers), CompoundVEffect.PowerTier.C);
            tierNames.clear();
            for (Object[] e : TIER_DEFAULTS) {
                tierNames.put((String) e[0], cfg.getString("tierOf." + e[0], "tiers", (String) e[1], "Power tier of this power", tiers));
            }
            for (int t = 0; t < TIER_IDS.length; t++) {
                for (int k = 0; k < TIER_KEYS.length; k++) {
                    tierStats[t][k] = d(cfg, "tier" + TIER_IDS[t], "tier" + TIER_IDS[t] + "." + TIER_KEYS[k],
                            TIER_DEFAULT_STATS[t][k], -50.0, 50.0, "Tier stat");
                }
            }

            String sy = "systems";
            persistPowersOnDeath = cfg.getBoolean("persistPowersOnDeath", sy, false, "Whether Compound V powers persist through death");
            persistFailureEffectsOnDeath = cfg.getBoolean("persistFailureEffectsOnDeath", sy, false, "If persistPowersOnDeath is on, also keep failure effects after death");
            virusRemovesPowerOnDeath = cfg.getBoolean("virusRemovesPowerOnDeath", sy, true, "If persistPowersOnDeath is on and the player has the virus, dying removes one power");
            exclusivePowers = cfg.getBoolean("exclusivePowers", sy, false, "If true, each power can be held by a limited number of players at once (see maxPlayersWithPower.*)");
            powerClaimExpiryDays = cfg.getInt("powerClaimExpiryDays", sy, -1, -1, 3650, "Days after which an offline player's claim on a power expires (-1 = never)");
            exclusiveFallbackMode = cfg.getString("exclusiveFallbackMode", sy, "POWER", "What a player gets when every power is taken: POWER (the fallback power) or FAILURE (a failure effect)", new String[] {"POWER", "FAILURE"});
            exclusiveFallbackPower = cfg.getString("exclusiveFallbackPower", sy, "generic", "Power given when exclusiveFallbackMode is POWER (effect id, namespace optional)");
            powerCapBlocksUpgrades = cfg.getBoolean("powerCapBlocksUpgrades", sy, true, "If true, a V1 power-to-power upgrade is blocked when the target power is already at its cap");
            nullifyKeepsCombatBuffs = cfg.getBoolean("nullifyKeepsCombatBuffs", sy, false, "If true, a nullification field leaves the powers in nullifyKeptPowers working");
            nullifyKept.clear();
            for (String id : cfg.getStringList("nullifyKeptPowers", sy, new String[] {"berserker"}, "Powers that keep working inside a nullification field when nullifyKeepsCombatBuffs is on")) {
                nullifyKept.add(stripNamespace(id));
            }
            nullifyDisablesCasterHealing = cfg.getBoolean("nullifyDisablesCasterHealing", sy, false, "If true, the player projecting a nullification field cannot naturally regenerate while it is active");
            nullifyRadius = d(cfg, sy, "nullifyRadius", 10.0, 1.0, 64.0, "Radius (in blocks) of the nullification aura");
            virusDisablesPlayerPowers = cfg.getBoolean("virusDisablesPlayerPowers", sy, true, "Whether the Virus effect switches off a player's powers");
            virusDisablesMobPowers = cfg.getBoolean("virusDisablesMobPowers", sy, true, "Whether the Virus effect switches off a mob's powers");
            irradiationWeakensSupes = cfg.getBoolean("irradiationWeakensSupes", sy, false, "If true, enough irradiation switches off powers");
            irradiationWeakenMinLevel = cfg.getInt("irradiationWeakenMinLevel", sy, 1, 0, 10, "Minimum Irradiated level (0 = first level) that switches off powers when irradiationWeakensSupes is on");
            irradiationImmune.clear();
            for (String id : cfg.getStringList("irradiationImmunePowers", sy, new String[] {"chest_blast"}, "Powers that keep working while irradiated")) {
                irradiationImmune.add(stripNamespace(id));
            }
            luckDropBonus = cfg.getBoolean("luckDropBonus", sy, true, "Luck gives extra drops when mining (random bonus up to the Luck level; not with Fortune or Silk Touch tools)");
            powerCaps.clear();
            for (String name : ALL_POWER_NAMES) {
                powerCaps.put(name, cfg.getInt("maxPlayersWithPower." + name, "powercaps", -1, -1, Integer.MAX_VALUE,
                        "Max players that can hold this power at once when exclusivePowers is on (-1 = unlimited)"));
            }

            String h = "hud";
            hudVisible = cfg.getBoolean("hudVisible", h, true, "Show the power info panel on screen (can also be toggled in game with the HUD key)");
            hudCorner = cfg.getString("hudCorner", h, "TOP_LEFT", "Where the panel is drawn", new String[] {"TOP_LEFT", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT"});
            hudScale = d(cfg, h, "hudScale", 1.0, 0.5, 2.0, "Size of the panel text");

            String np = "powers";
            mimicDuration = cfg.getInt("mimicDuration", np, 600, 20, Integer.MAX_VALUE, "Duration (in ticks) of a power copied with Mimic (600 = 30 seconds)");
            aimlockHomingStrength = d(cfg, np, "aimlockHomingStrength", 0.25, 0.0, 1.0, "How aggressively homing projectiles turn toward the locked target each tick (0 = none, 1 = instant)");
            aimlockRange = d(cfg, np, "aimlockRange", 96.0, 1.0, 512.0, "Maximum range at which Aimlock can lock onto a target");
            chestBlastBeamDamage = d(cfg, np, "chestBlastBeamDamage", 3.0, 0.0, 1000.0, "Damage per tick of the Chest Blast beam");
            chestBlastBlockBreakChance = d(cfg, np, "chestBlastBlockBreakChance", 0.0, 0.0, 1.0, "Chance per tick per block of the beam destroying blocks (0 = disabled; values above 0 cause lag)");
            chestBlastBlockBreakDrops = cfg.getBoolean("chestBlastBlockBreakDrops", np, false, "Whether beam block breaking drops items");
            chestBlastBlockedByWalls = cfg.getBoolean("chestBlastBlockedByWalls", np, true, "Whether walls stop the Chest Blast beam");
            chestBlastBurstDamage = d(cfg, np, "chestBlastBurstDamage", 8.0, 0.0, 1000.0, "Max damage of the initial Chest Blast burst at point blank");
            chestBlastChargeTime = cfg.getInt("chestBlastChargeTime", np, 200, 20, Integer.MAX_VALUE, "Charge-up time (ticks) before the Chest Blast fires (200 = 10 s)");
            chestBlastCooldown = cfg.getInt("chestBlastCooldown", np, 1200, 0, Integer.MAX_VALUE, "Cooldown (ticks) after the Chest Blast ends (1200 = 60 s)");
            chestBlastDuration = cfg.getInt("chestBlastDuration", np, 80, 20, Integer.MAX_VALUE, "Duration (ticks) of the beam (80 = 4 s)");
            chestBlastNovaBreaksBlocks = cfg.getBoolean("chestBlastNovaBreaksBlocks", np, true, "Whether the nova destroys blocks");
            chestBlastNovaChargeTime = cfg.getInt("chestBlastNovaChargeTime", np, 200, 0, Integer.MAX_VALUE, "Charge time (ticks) of the nova (sneak + key)");
            chestBlastNovaDamage = d(cfg, np, "chestBlastNovaDamage", 15.0, 0.0, 100.0, "Damage of the nova");
            chestBlastNovaEnabled = cfg.getBoolean("chestBlastNovaEnabled", np, true, "If true, sneak + key triggers the nova; if false it fires the normal beam");
            chestBlastNovaKnockback = d(cfg, np, "chestBlastNovaKnockback", 2.5, 0.0, 10.0, "Knockback of the nova");
            chestBlastNovaPower = d(cfg, np, "chestBlastNovaPower", 10.0, 0.0, 50.0, "Explosion power of the nova (TNT is 4.0)");
            chestBlastNovaRadius = d(cfg, np, "chestBlastNovaRadius", 8.0, 2.0, 32.0, "Radius of the nova");
            chestBlastRange = cfg.getInt("chestBlastRange", np, 32, 8, 256, "Range (blocks) of the Chest Blast beam");
            chestBlastShieldBlocksStrip = cfg.getBoolean("chestBlastShieldBlocksStrip", np, true, "A blocking shield stops the beam from stripping powers");
            chestBlastStripsInvincible = cfg.getBoolean("chestBlastStripsInvincible", np, true, "Whether the beam can strip Invincibility");
            chestBlastStripsPowers = cfg.getBoolean("chestBlastStripsPowers", np, true, "Whether the beam strips powers from what it hits");
            explosiveBlastRadius = d(cfg, np, "explosiveBlastRadius", 4.0, 1.0, 20.0, "Blast radius of the Explosive power (creeper is 3.0)");
            explosiveCooldown = cfg.getInt("explosiveCooldown", np, 600, 0, Integer.MAX_VALUE, "Cooldown (ticks) for Explosive (600 = 30 s)");
            explosivePlayerBlockDamage = cfg.getBoolean("explosivePlayerBlockDamage", np, true, "Whether the player's Explosive power destroys blocks");
            healingSelfDelayTicks = cfg.getInt("healingSelfDelayTicks", np, 50, 0, 600, "Ticks without damage before self-healing (sneak + hold) starts");
            healingSelfPerTick = d(cfg, np, "healingSelfPerTick", 0.2, 0.0, 20.0, "Self-heal rate in HP per tick");
            petrifyingGazeAffectsPlayers = cfg.getBoolean("petrifyingGazeAffectsPlayers", np, true, "Whether Petrifying Gaze can freeze other players");
            petrifyingGazeRange = d(cfg, np, "petrifyingGazeRange", 40.0, 5.0, 128.0, "Range (blocks) of Petrifying Gaze");
            powerplexDischargeDamage = d(cfg, np, "powerplexDischargeDamage", 2.0, 0.0, 50.0, "Power Absorption: burst damage at full charge");
            powerplexDischargeRadius = d(cfg, np, "powerplexDischargeRadius", 5.0, 1.0, 32.0, "Power Absorption: burst radius");
            powerplexDischargeTickRate = cfg.getInt("powerplexDischargeTickRate", np, 4, 1, 40, "Power Absorption: ticks between discharge pulses");
            powerplexFocusDamage = d(cfg, np, "powerplexFocusDamage", 8.0, 0.0, 100.0, "Power Absorption: damage per pulse to a focused target");
            powerplexFocusRange = d(cfg, np, "powerplexFocusRange", 12.0, 1.0, 48.0, "Power Absorption: max range to acquire a focused target");
            pyroChargeEnabled = cfg.getBoolean("pyroChargeEnabled", np, true, "Hold to charge fireballs (if false, one fireball per press)");
            pyroChargeRegenTicks = cfg.getInt("pyroChargeRegenTicks", np, 40, 1, Integer.MAX_VALUE, "Ticks to regenerate one stored fireball");
            pyroFlameWaveCooldown = cfg.getInt("pyroFlameWaveCooldown", np, 50, 0, Integer.MAX_VALUE, "Cooldown (ticks) of the flame wave");
            pyroFlameWaveDamage = d(cfg, np, "pyroFlameWaveDamage", 8.0, 0.0, 100.0, "Peak damage of the flame wave");
            pyroFlameWaveFireSeconds = cfg.getInt("pyroFlameWaveFireSeconds", np, 6, 0, 120, "Seconds mobs caught in the flame wave burn");
            pyroFlameWaveRadius = d(cfg, np, "pyroFlameWaveRadius", 6.0, 1.0, 32.0, "Radius of the sneak + key flame wave");
            pyroMaxChargeTime = cfg.getInt("pyroMaxChargeTime", np, 40, 1, Integer.MAX_VALUE, "Ticks to fully charge a fireball");
            pyroMaxCharges = cfg.getInt("pyroMaxCharges", np, 3, 1, 64, "Maximum fireballs stored");
            pyroMaxExplosion = d(cfg, np, "pyroMaxExplosion", 4.0, 0.0, 50.0, "Explosion power of a fully charged fireball");
            pyroMaxSpeed = d(cfg, np, "pyroMaxSpeed", 2.5, 0.1, 10.0, "Speed of a fully charged fireball");
            pyroMinExplosion = d(cfg, np, "pyroMinExplosion", 1.0, 0.0, 50.0, "Explosion power of a tapped fireball");
            pyroMinSpeed = d(cfg, np, "pyroMinSpeed", 1.2, 0.1, 10.0, "Speed of a tapped fireball");
            pyroFireballBreaksBlocks = cfg.getBoolean("pyroFireballBreaksBlocks", np, true, "Whether fireball explosions destroy blocks");
            sonicScreamCooldownTicks = cfg.getInt("sonicScreamCooldownTicks", np, 300, 0, 12000, "Sonic Scream cooldown (ticks)");
            sonicScreamDamage = d(cfg, np, "sonicScreamDamage", 10.0, 0.0, 100.0, "Sonic Scream damage");
            sonicScreamPlayerDamageMult = d(cfg, np, "sonicScreamPlayerDamageMult", 0.5, 0.0, 1.0, "Sonic Scream damage multiplier against players");
            telekinesisGrabsPlayers = cfg.getBoolean("telekinesisGrabsPlayers", np, true, "Whether Telekinesis can grab other players");
            telekinesisHoldDistance = d(cfg, np, "telekinesisHoldDistance", 4.0, 1.0, 32.0, "How far in front of you a held entity floats");
            telekinesisHoldStrength = d(cfg, np, "telekinesisHoldStrength", 0.4, 0.05, 2.0, "How snappily a held entity follows your aim");
            telekinesisLaunchDamage = d(cfg, np, "telekinesisLaunchDamage", 4.0, 0.0, 100.0, "Damage to a launched entity (0 = none)");
            telekinesisLaunchForce = d(cfg, np, "telekinesisLaunchForce", 2.5, 0.0, 20.0, "Speed given to a launched entity");
            telekinesisLaunchRange = d(cfg, np, "telekinesisLaunchRange", 5.0, 1.0, 32.0, "A held entity is launched only if reeled within this distance, otherwise dropped");
            telekinesisRange = d(cfg, np, "telekinesisRange", 48.0, 1.0, 256.0, "Max distance at which Telekinesis can grab");
            telekinesisScrollMaxDistance = d(cfg, np, "telekinesisScrollMaxDistance", 32.0, 1.0, 256.0, "Maximum hold distance reachable with the mouse wheel");
            telekinesisScrollMinDistance = d(cfg, np, "telekinesisScrollMinDistance", 2.0, 1.0, 64.0, "Minimum hold distance reachable with the mouse wheel");
            uncontrolledExplosionBreaksBlocks = cfg.getBoolean("uncontrolledExplosionBreaksBlocks", np, true, "Whether the Uncontrolled Explosion failure destroys blocks");
            uncontrolledTeleportChance = d(cfg, np, "uncontrolledTeleportChance", 0.015, 0.0, 1.0, "Chance per check that the Uncontrolled Teleport failure teleports you (set 1.0 to test it)");
            uncontrolledTeleportInterval = cfg.getInt("uncontrolledTeleportInterval", np, 80, 1, 12000, "Ticks between Uncontrolled Teleport checks (set 20 to test it)");
            uncontrolledExplosionPower = d(cfg, np, "uncontrolledExplosionPower", 6.0, 0.0, 50.0, "Explosion power of the Uncontrolled Explosion failure (TNT is 4.0)");
            hudConfig = cfg;
        } finally {
            if (cfg.hasChanged()) {
                cfg.save();
            }
        }
    }

    private static double d(Configuration cfg, String cat, String key, double def, double min, double max, String comment) {
        return cfg.get(cat, key, def, comment, min, max).getDouble();
    }

    private static CompoundVEffect.PowerTier parseTier(String s, CompoundVEffect.PowerTier fallback) {
        try {
            return CompoundVEffect.PowerTier.valueOf(s.trim().toUpperCase());
        } catch (Exception ex) {
            return fallback;
        }
    }

    // ---- weights ----
    public static int regularWeight(String name) {
        Integer w = regularWeights.get(name);
        return w == null ? 0 : w;
    }

    public static int failureWeight(String name) {
        Integer w = failureWeights.get(name);
        return w == null ? 0 : w;
    }

    public static int v1Weight(String name) {
        Integer w = v1Weights.get(name);
        return w == null ? 0 : w;
    }

    // ---- tiers ----
    public static double tierStat(CompoundVEffect.PowerTier t, int index) {
        return tierStats[t.ordinal()][index];
    }

    public static CompoundVEffect.PowerTier getEffectTier(Potion effect) {
        CompoundVEffect.PowerTier t = effectTierMap.get(effect);
        return t == null ? defaultPowerTier : t;
    }

    public static void rebuildTierMap() {
        effectTierMap.clear();
        mapTier(ModPotions.INVINCIBLE, "invincible");
        mapTier(ModPotions.INSTAKILL, "instakill");
        mapTier(ModPotions.TELEPORT, "teleport");
        mapTier(ModPotions.LIFESTEAL, "lifesteal");
        mapTier(ModPotions.BERSERKER, "berserker");
        mapTier(ModPotions.CREATIVE_FLIGHT, "creative_flight");
        mapTier(ModPotions.ENHANCED_REGEN, "enhanced_regen");
        mapTier(ModPotions.NIGHT_VISION, "night_vision");
        mapTier(ModPotions.INVISIBILITY, "invisibility");
        mapTier(ModPotions.LUCK, "luck");
        mapTier(ModPotions.LEVITATION, "levitation");
        mapTier(ModPotions.PROJECTILE_IMMUNITY, "projectile_immunity");
        mapTier(ModPotions.CHEST_BLAST, "chest_blast");
        mapTier(ModPotions.POWER_ABSORPTION, "power_absorption");
        mapTier(ModPotions.NULLIFY, "nullify");
        mapTier(ModPotions.HEAD_POP, "head_pop");
        mapTier(ModPotions.LEAP, "leap");
        mapTier(ModPotions.AIMLOCK, "aimlock");
        mapTier(ModPotions.PYROKINESIS, "pyrokinesis");
        mapTier(ModPotions.TELEKINESIS, "telekinesis");
        mapTier(ModPotions.HEALING, "healing");
        mapTier(ModPotions.EXPLOSIVE, "explosive");
        mapTier(ModPotions.PETRIFYING_GAZE, "petrifying_gaze");
        mapTier(ModPotions.MIND_CONTROL, "mind_control");
        mapTier(ModPotions.MIMIC, "mimic");
        mapTier(ModPotions.SONIC_SCREAM, "sonic_scream");
        mapTier(ModPotions.ATOM_CHARGING, "atom_charging");
        mapTier(ModPotions.RADIOACTIVE, "radioactive");
    }

    private static void mapTier(Potion potion, String key) {
        String name = tierNames.get(key);
        if (potion != null && name != null) {
            effectTierMap.put(potion, parseTier(name, defaultPowerTier));
        }
    }

    /** Chance in percent; location is a chest table name (or "elder_guardian"), serum one of SERUMS. */
    public static int lootChance(String location, String serum) {
        Integer c = lootChances.get(location + "." + serum);
        return c == null ? 0 : c;
    }

    private static String stripNamespace(String id) {
        String s = id == null ? "" : id.trim();
        int i = s.indexOf(':');
        return i >= 0 ? s.substring(i + 1) : s;
    }

    private static String nameOf(Potion power) {
        return power.getRegistryName() == null ? "" : power.getRegistryName().getResourcePath();
    }

    public static boolean isNullifyKept(Potion power) {
        return nullifyKept.contains(nameOf(power));
    }

    public static boolean isIrradiationImmune(Potion power) {
        return irradiationImmune.contains(nameOf(power));
    }

    /** Max number of players that may hold this power at once, or -1 for unlimited. */
    public static int getPowerCap(Potion power) {
        Integer cap = power == null ? null : powerCaps.get(nameOf(power));
        return cap == null ? -1 : cap;
    }

    /** The power given when every power is taken (exclusive mode), or null. */
    public static Potion getFallbackPower() {
        return Potion.getPotionFromResourceLocation(exclusiveFallbackPower.contains(":") ? exclusiveFallbackPower
                : "compound_v:" + exclusiveFallbackPower);
    }

    /** Saves the HUD visibility chosen in game with the HUD key. */
    public static void setHudVisible(boolean visible) {
        hudVisible = visible;
        if (hudConfig != null) {
            hudConfig.get("hud", "hudVisible", true).set(visible);
            hudConfig.save();
        }
    }
}
