package blueduck.compound_v.effect;

import net.minecraft.entity.EntityLivingBase;

/** A plain marker effect (Nullified, Virus): it only exists so that other code can test for it. */
public class StatusEffect extends IconPotion {
    public StatusEffect(String name, boolean bad, int color) {
        super(name, bad, color);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return false;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
    }
}
