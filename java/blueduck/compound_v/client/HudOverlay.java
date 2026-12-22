package blueduck.compound_v.client;

import blueduck.compound_v.CompoundVMod;
import blueduck.compound_v.Config;
import blueduck.compound_v.effect.CompoundVEffect;
import blueduck.compound_v.effect.MimicEffect;
import blueduck.compound_v.effect.negative.BadCompoundVEffect;
import blueduck.compound_v.registry.ModPotions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.List;

/** On-screen panel: which power(s) you have and how to use them. Toggle with the HUD key (default H). */
@Mod.EventBusSubscriber(modid = CompoundVMod.MODID, value = Side.CLIENT)
public class HudOverlay {
    private static final int MAX_POWERS = 8;
    private static final int WRAP_WIDTH = 230;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!Config.hudVisible || mc.player == null || mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        List<String> lines = buildLines(mc.player, fr);
        if (lines.isEmpty()) {
            return;
        }
        float scale = (float) Config.hudScale;
        ScaledResolution res = event.getResolution();
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, fr.getStringWidth(line));
        }
        int lineHeight = fr.FONT_HEIGHT + 2;
        int height = lines.size() * lineHeight;
        int margin = 4;
        float screenW = res.getScaledWidth() / scale;
        float screenH = res.getScaledHeight() / scale;
        String corner = Config.hudCorner == null ? "TOP_LEFT" : Config.hudCorner;
        float x = corner.endsWith("RIGHT") ? screenW - width - margin : margin;
        float y = corner.startsWith("BOTTOM") ? screenH - height - margin - 24 : margin;

        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, 1.0F);
        Gui.drawRect((int) x - 3, (int) y - 3, (int) x + width + 3, (int) y + height + 1, 0x88000000);
        for (int i = 0; i < lines.size(); i++) {
            fr.drawStringWithShadow(lines.get(i), x, y + i * lineHeight, 0xFFFFFF);
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static List<String> buildLines(EntityPlayer player, FontRenderer fr) {
        List<CompoundVEffect> powers = new ArrayList<CompoundVEffect>();
        List<PotionEffect> instances = new ArrayList<PotionEffect>();
        // real powers first, failure effects after them
        for (int pass = 0; pass < 2; pass++) {
            for (PotionEffect inst : player.getActivePotionEffects()) {
                if (inst.getPotion() instanceof CompoundVEffect) {
                    boolean bad = inst.getPotion() instanceof BadCompoundVEffect;
                    if ((pass == 0) != bad) {
                        powers.add((CompoundVEffect) inst.getPotion());
                        instances.add(inst);
                    }
                }
            }
        }
        boolean hasMimic = player.isPotionActive(ModPotions.MIMIC);
        List<String> lines = new ArrayList<String>();
        boolean hasWheel = false;
        String wheelKey = "";
        for (int i = 0; i < powers.size() && i < MAX_POWERS; i++) {
            CompoundVEffect power = powers.get(i);
            PotionEffect inst = instances.get(i);
            boolean bad = power instanceof BadCompoundVEffect;
            int amp = inst.getAmplifier();
            int max = power.getMaxAmplifier();
            boolean usesKey = KeyBindings.POWER_KEYS.containsKey(power.effectName);
            String keyName = KeyBindings.keyFor(power.effectName).getDisplayName();
            boolean borrowed = hasMimic && !(power instanceof MimicEffect) && !bad;

            StringBuilder title = new StringBuilder();
            title.append(bad ? "\u00a7c" : "\u00a7e").append("\u00a7l").append(I18n.format("power.compound_v." + power.effectName));
            if (max > 0 || amp > 0) {
                title.append("\u00a7r\u00a77 ").append(I18n.format("hud.compound_v.level", amp + 1, Math.max(max, amp) + 1));
            }
            if (usesKey) {
                title.append("\u00a7r\u00a7f [").append(keyName).append("]");
            }
            if (!inst.getIsPotionDurationMax()) {
                int seconds = inst.getDuration() / 20;
                title.append("\u00a7r\u00a7b ").append(String.format("(%d:%02d)", seconds / 60, seconds % 60));
            }
            if (CompoundVEffect.arePowersSuppressed(player, power)) {
                title.append("\u00a7r\u00a74 ").append(I18n.format("hud.compound_v.suppressed"));
            }
            lines.add(title.toString());
            for (Object wrapped : fr.listFormattedStringToWidth("\u00a77" + I18n.format("hint.compound_v." + power.effectName, keyName), WRAP_WIDTH)) {
                lines.add(String.valueOf(wrapped));
            }
            // how to raise the level / make it permanent
            String upgrade = null;
            if (!bad) {
                if (borrowed) {
                    upgrade = I18n.format("hud.compound_v.borrowed");
                } else if (!inst.getIsPotionDurationMax()) {
                    upgrade = I18n.format("hud.compound_v.temp");
                } else if (max > 0) {
                    if (amp < max) {
                        upgrade = I18n.format(Config.levelUpOnDrink ? "hud.compound_v.levelup" : "hud.compound_v.levelup_v1only", amp + 1, max + 1);
                    } else {
                        upgrade = I18n.format(Config.v1LevelUpMaxed ? "hud.compound_v.levelmax_v1" : "hud.compound_v.levelmax", amp + 1, max + 1);
                    }
                } else {
                    upgrade = I18n.format("hud.compound_v.single");
                }
            }
            if (upgrade != null) {
                for (Object wrapped : fr.listFormattedStringToWidth("\u00a73" + upgrade, WRAP_WIDTH)) {
                    lines.add(String.valueOf(wrapped));
                }
            }
            if (power.usesScrollWheel()) {
                hasWheel = true;
                wheelKey = keyName;
            }
        }
        if (powers.size() > MAX_POWERS) {
            lines.add("\u00a77+" + (powers.size() - MAX_POWERS));
        }
        if (player.isPotionActive(ModPotions.VIRUS)) {
            lines.add("\u00a72" + I18n.format("hud.compound_v.virus"));
        }
        if (player.isPotionActive(ModPotions.NULLIFIED)) {
            lines.add("\u00a78" + I18n.format("hud.compound_v.nullified"));
        }
        PotionEffect irradiated = player.getActivePotionEffect(ModPotions.IRRADIATED);
        if (irradiated != null) {
            lines.add("\u00a7a" + I18n.format("hud.compound_v.irradiated", irradiated.getAmplifier() + 1));
        }
        if (lines.isEmpty()) {
            return lines;
        }
        if (hasWheel) {
            lines.add("\u00a77" + I18n.format("hud.compound_v.wheel", wheelKey));
        }
        lines.add("\u00a78" + I18n.format("hud.compound_v.keys", KeyBindings.POWER_KEY.getDisplayName()));
        lines.add("\u00a78" + I18n.format("hud.compound_v.toggle", KeyBindings.HUD_KEY.getDisplayName()));
        return lines;
    }
}
