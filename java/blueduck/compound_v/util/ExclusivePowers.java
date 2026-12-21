package blueduck.compound_v.util;

import blueduck.compound_v.Config;
import blueduck.compound_v.effect.CompoundVEffect;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;

import java.time.LocalDate;
import java.util.UUID;

/** "Exclusive powers" mode: each power may be held by a limited number of players (maxPlayersWithPower.*). */
public final class ExclusivePowers {
    private ExclusivePowers() {
    }

    public static boolean enabled() {
        return Config.exclusivePowers;
    }

    private static long today() {
        return LocalDate.now().toEpochDay();
    }

    private static String key(Potion power) {
        return power.getRegistryName() == null ? "" : power.getRegistryName().toString();
    }

    /** Can this player still get this power (free slot, or they already hold it)? */
    public static boolean isAvailable(MinecraftServer server, Potion power, UUID forPlayer) {
        if (!enabled() || server == null || power == null) {
            return true;
        }
        int cap = Config.getPowerCap(power);
        if (cap < 0) {
            return true;
        }
        PowerClaims claims = PowerClaims.get(server);
        if (forPlayer != null && claims.holds(key(power), forPlayer)) {
            return true;
        }
        return claims.holderCount(key(power)) < cap;
    }

    public static void claim(EntityPlayerMP player, Potion power) {
        if (enabled() && player != null && power != null && Config.getPowerCap(power) >= 0) {
            PowerClaims.get(player.getServer()).claim(key(power), player.getUniqueID(), today());
        }
    }

    public static void release(EntityPlayerMP player, Potion power) {
        if (enabled() && player != null && power != null) {
            PowerClaims.get(player.getServer()).release(key(power), player.getUniqueID());
        }
    }

    public static void releaseAll(EntityPlayerMP player) {
        if (enabled() && player != null) {
            PowerClaims.get(player.getServer()).releaseAll(player.getUniqueID());
        }
    }

    /** On login: drop claims for powers the player no longer has, add claims for ones they do have. */
    public static void reconcile(EntityPlayerMP player) {
        if (!enabled() || player == null) {
            return;
        }
        PowerClaims claims = PowerClaims.get(player.getServer());
        claims.expireStale(today(), Config.powerClaimExpiryDays);
        UUID id = player.getUniqueID();
        for (String name : claims.powersHeldBy(id)) {
            Potion potion = Potion.getPotionFromResourceLocation(name);
            if (potion == null || !player.isPotionActive(potion)) {
                claims.release(name, id);
            }
        }
        for (PotionEffect inst : player.getActivePotionEffects()) {
            Potion potion = inst.getPotion();
            if (potion instanceof CompoundVEffect && Config.getPowerCap(potion) >= 0 && !claims.holds(key(potion), id)) {
                claims.claim(key(potion), id, today());
            }
        }
        claims.touch(id, today());
    }
}
