package blueduck.compound_v;

import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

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

    // ---- loot ----
    public static boolean addToNetherFortress = true;      // replaces bastions
    public static boolean addToEndCities = true;
    public static boolean addToWoodlandMansion = true;     // replaces ancient cities
    public static boolean addV1ToEndCities = true;
    public static boolean addV1ToWoodlandMansion = true;

    // ---- weights ----
    private static final Object[][] REGULAR_DEFAULTS = {
            {"generic", 5}, {"speedster", 5}, {"teleportation", 5}, {"lifesteal", 3},
            {"invisibility", 5}, {"night_vision", 5}, {"levitation", 5}, {"invincible", 1},
            {"creative_flight", 3}, {"enhanced_regen", 8}, {"instakill", 1}, {"berserker", 5},
            {"projectile_immunity", 5}, {"luck", 3}
    };
    private static final Object[][] FAILURE_DEFAULTS = {
            {"slowness", 5}, {"floating", 5}, {"blindness", 5}, {"wither", 8}
    };
    private static final Object[][] V1_DEFAULTS = {
            {"speedster", 3}, {"creative_flight", 2}, {"instakill", 1}, {"invincible", 1}
    };
    private static final Object[][] TIER_DEFAULTS = {
            {"invincible", "S"}, {"instakill", "S"}, {"teleport", "B"}, {"lifesteal", "B"},
            {"berserker", "B"}, {"creative_flight", "C"}, {"enhanced_regen", "C"},
            {"night_vision", "C"}, {"invisibility", "C"}, {"luck", "D"}, {"levitation", "D"},
            {"projectile_immunity", "D"}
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

            String l = "loot";
            addToNetherFortress = cfg.getBoolean("add_to_nether_fortress", l, true, "Add Temp V to Nether Fortress chests (1.12.2 replacement for bastions)");
            addToEndCities = cfg.getBoolean("add_to_end_cities", l, true, "Add Compound V and Temp V to End City chests");
            addToWoodlandMansion = cfg.getBoolean("add_to_woodland_mansion", l, true, "Add Compound V / Temp V to Woodland Mansion chests (1.12.2 replacement for ancient cities)");
            addV1ToEndCities = cfg.getBoolean("add_v1_to_end_cities", l, true, "Add V1 to End City chests");
            addV1ToWoodlandMansion = cfg.getBoolean("add_v1_to_woodland_mansion", l, true, "Add V1 to Woodland Mansion chests");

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
    }

    private static void mapTier(Potion potion, String key) {
        String name = tierNames.get(key);
        if (potion != null && name != null) {
            effectTierMap.put(potion, parseTier(name, defaultPowerTier));
        }
    }
}
