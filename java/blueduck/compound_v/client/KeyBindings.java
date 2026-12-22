package blueduck.compound_v.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.util.LinkedHashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class KeyBindings {
    public static final String KEY_CATEGORY = "key.category.compound_v.compound_v";
    public static final String KEY_CATEGORY_POWERS = "key.category.compound_v.powers";
    public static final String KEY_ACTIVATE = "key.category.compound_v.activate_power";
    public static final String KEY_TOGGLE_HUD = "key.category.compound_v.toggle_hud";

    /** Powers that are used with a key. Each can get a key of its own (unbound by default). */
    public static final String[] KEY_POWERS = {
            "speedster", "teleport", "invisibility", "night_vision", "levitation", "leap", "healing", "radioactive",
            "explosive", "nullify", "mimic", "mind_control", "power_absorption", "aimlock", "atom_charging",
            "sonic_scream", "head_pop", "pyrokinesis", "telekinesis", "chest_blast"
    };

    public static final KeyBinding HUD_KEY = new KeyBinding(KEY_TOGGLE_HUD, KeyConflictContext.IN_GAME, Keyboard.KEY_H, KEY_CATEGORY);
    public static final KeyBinding POWER_KEY = new KeyBinding(KEY_ACTIVATE, KeyConflictContext.IN_GAME, Keyboard.KEY_V, KEY_CATEGORY);

    public static final Map<String, KeyBinding> POWER_KEYS = new LinkedHashMap<String, KeyBinding>();

    static {
        for (String name : KEY_POWERS) {
            POWER_KEYS.put(name, new KeyBinding("key.compound_v.power." + name, KeyConflictContext.IN_GAME,
                    Keyboard.KEY_NONE, KEY_CATEGORY_POWERS));
        }
    }

    /** True if the player gave this power a key of its own. */
    public static boolean hasOwnKey(String powerName) {
        KeyBinding kb = POWER_KEYS.get(powerName);
        return kb != null && kb.getKeyCode() != Keyboard.KEY_NONE;
    }

    /** The key that drives this power: its own key if set, otherwise the common power key. */
    public static KeyBinding keyFor(String powerName) {
        return hasOwnKey(powerName) ? POWER_KEYS.get(powerName) : POWER_KEY;
    }
}
