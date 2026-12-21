package blueduck.compound_v.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
public class KeyBindings {
    public static final String KEY_CATEGORY = "key.category.compound_v.compound_v";
    public static final String KEY_ACTIVATE = "key.category.compound_v.activate_power";

    public static final String KEY_TOGGLE_HUD = "key.category.compound_v.toggle_hud";

    public static final KeyBinding HUD_KEY = new KeyBinding(KEY_TOGGLE_HUD, KeyConflictContext.IN_GAME, Keyboard.KEY_H, KEY_CATEGORY);
    public static final KeyBinding POWER_KEY = new KeyBinding(KEY_ACTIVATE, KeyConflictContext.IN_GAME, Keyboard.KEY_V, KEY_CATEGORY);
}
