package blueduck.compound_v.effect;

import blueduck.compound_v.CompoundVMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A potion with its own 18x18 icon (textures/mob_effect/NAME.png) instead of a slot in the vanilla icon sheet. */
public class IconPotion extends Potion {
    private final ResourceLocation icon;
    public final String effectName;

    public IconPotion(String name, boolean bad, int color) {
        super(bad, color);
        this.effectName = name;
        this.setRegistryName(CompoundVMod.MODID, name);
        this.setPotionName("effect." + CompoundVMod.MODID + "." + name);
        this.icon = new ResourceLocation(CompoundVMod.MODID, "textures/mob_effect/" + name + ".png");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        this.drawIcon(mc, x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        this.drawIcon(mc, x + 3, y + 3, alpha);
    }

    @SideOnly(Side.CLIENT)
    private void drawIcon(Minecraft mc, int x, int y, float alpha) {
        mc.getTextureManager().bindTexture(this.icon);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 18, 18, 18.0F, 18.0F);
    }
}
