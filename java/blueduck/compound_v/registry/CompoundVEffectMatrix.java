package blueduck.compound_v.registry;

import blueduck.compound_v.util.CompoundVEffectGiver;
import net.minecraft.potion.Potion;

import java.util.ArrayList;

/** Weighted pools (an entry is stored "weight" times, exactly like the original mod). */
public class CompoundVEffectMatrix {
    public static final ArrayList<CompoundVEffectGiver> EFFECT_MATRIX = new ArrayList<CompoundVEffectGiver>();
    public static final ArrayList<CompoundVEffectGiver> FAILURE_MATRIX = new ArrayList<CompoundVEffectGiver>();
    public static final ArrayList<CompoundVEffectGiver> V1_EFFECT_MATRIX = new ArrayList<CompoundVEffectGiver>();

    public static void clear() {
        EFFECT_MATRIX.clear();
        FAILURE_MATRIX.clear();
        V1_EFFECT_MATRIX.clear();
    }

    public static void addEffect(CompoundVEffectGiver effect, int weight) {
        add(EFFECT_MATRIX, effect, weight);
    }

    public static void addFailureEffect(CompoundVEffectGiver effect, int weight) {
        add(FAILURE_MATRIX, effect, weight);
    }

    public static void addV1Effect(CompoundVEffectGiver effect, int weight) {
        add(V1_EFFECT_MATRIX, effect, weight);
    }

    private static void add(ArrayList<CompoundVEffectGiver> list, CompoundVEffectGiver effect, int weight) {
        for (int i = 0; i < weight; i++) {
            list.add(effect);
        }
    }

    /** Highest amplifier any pool allows for this power, or -1 if it is in no pool. */
    public static int getMaxLevel(Potion effect) {
        int max = -1;
        for (ArrayList<CompoundVEffectGiver> pool : new ArrayList[] {EFFECT_MATRIX, FAILURE_MATRIX, V1_EFFECT_MATRIX}) {
            for (CompoundVEffectGiver giver : pool) {
                if (giver.potion == effect && giver.levels > max) {
                    max = giver.levels;
                }
            }
        }
        return max;
    }
}
