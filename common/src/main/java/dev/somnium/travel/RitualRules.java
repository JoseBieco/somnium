package dev.somnium.travel;

public final class RitualRules {
    /** Três dias de jogo, o mesmo limite dos Phantoms. */
    private static final int MIN_TICKS_SINCE_REST = 72_000;

    private RitualRules() {}

    public static boolean canBegin(boolean overworld, int ticksSinceRest, boolean holdingFocus) {
        return overworld && ticksSinceRest >= MIN_TICKS_SINCE_REST && holdingFocus;
    }
}
