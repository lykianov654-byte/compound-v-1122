package blueduck.compound_v.effect;

/** Powers whose tier is decided by their level: D, C, B, A, S for levels 1..5 (Generic, Speedster). */
public abstract class LevelTierEffect extends CompoundVEffect {
    private static final PowerTier[] LEVEL_TO_TIER = {PowerTier.D, PowerTier.C, PowerTier.B, PowerTier.A, PowerTier.S};

    protected LevelTierEffect(String name) {
        super(name);
    }

    public static int maxTierAmplifier() {
        return LEVEL_TO_TIER.length - 1;
    }

    @Override
    public int getMaxAmplifier() {
        return maxTierAmplifier();
    }

    private static PowerTier tierForAmplifier(int amplifier) {
        if (amplifier < 0) {
            return PowerTier.D;
        }
        return amplifier >= LEVEL_TO_TIER.length ? PowerTier.S : LEVEL_TO_TIER[amplifier];
    }

    @Override
    public double getDamageReduction(int amplifier) {
        return tierForAmplifier(amplifier).getDamageReduction(0);
    }

    @Override
    public double getStrengthMultiplier(int amplifier) {
        return tierForAmplifier(amplifier).getStrengthMultiplier(0);
    }

    @Override
    public double getKnockbackReduction(int amplifier) {
        return tierForAmplifier(amplifier).getKnockbackReduction(0);
    }

    @Override
    public double getKnockbackDealtMultiplier(int amplifier) {
        return tierForAmplifier(amplifier).getKnockbackDealtMultiplier(0);
    }
}
