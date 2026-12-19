package blueduck.compound_v.api;

import net.minecraft.potion.Potion;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Lets other mods register "V1 turns power A into power B" upgrade paths. */
public final class CompoundVUpgrades {
    private static final Map<Potion, Potion> ADDON_PATHS = new ConcurrentHashMap<Potion, Potion>();

    private CompoundVUpgrades() {
    }

    public static void register(Potion from, Potion to) {
        if (from != null && to != null) {
            ADDON_PATHS.put(from, to);
        }
    }

    public static void unregister(Potion from) {
        if (from != null) {
            ADDON_PATHS.remove(from);
        }
    }

    public static Map<Potion, Potion> getRegisteredPaths() {
        return ADDON_PATHS;
    }
}
