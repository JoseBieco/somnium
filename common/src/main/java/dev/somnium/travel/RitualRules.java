package dev.somnium.travel;

public final class RitualRules {
    /** Três dias de jogo, o mesmo limite dos Phantoms. */
    private static final int MIN_TICKS_SINCE_REST = 72_000;

    private RitualRules() {}

    public static boolean canBegin(boolean overworld, int ticksSinceRest, boolean holdingFocus) {
        return overworld && ticksSinceRest >= MIN_TICKS_SINCE_REST && holdingFocus;
    }

    /** Avisa uma vez por dia, a partir do momento em que o ritual já funciona. */
    static boolean hintDue(boolean overworld, int ticksSinceRest, boolean visited) {
        return !visited && ticksSinceRest % 24_000 == 0 && canBegin(overworld, ticksSinceRest, true);
    }
}
