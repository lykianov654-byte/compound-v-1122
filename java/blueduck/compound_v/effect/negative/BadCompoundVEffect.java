package blueduck.compound_v.effect.negative;

import blueduck.compound_v.effect.CompoundVEffect;
import net.minecraft.entity.player.EntityPlayerMP;

/** Base class of the "failed injection" effects. */
public class BadCompoundVEffect extends CompoundVEffect {
    public BadCompoundVEffect(String name) {
        super(name, true);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int k = 80 >> amplifier;
        return k > 0 ? duration % k == 0 : true;
    }

    @Override
    public void activate(EntityPlayerMP player, int amplifier) {
    }
}
