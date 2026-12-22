package dev.somnium.worldgen;

public final class RadialProfile {
    public enum Zone {
        CLOUDGROVE(-0.75f), LAVENDER(-0.25f), PARALYSIS(0.25f), ABYSS(0.75f);

        public final float value;

        Zone(float value) { this.value = value; }
    }

    private RadialProfile() {}

    public static double nightmareChance(double r) { return 0.85 * clamp01((r - 600) / 600); }

    public static double abyssShare(double r) { return 0.70 * clamp01((r - 1000) / 600); }

    /** Os três u são uniformes em [0,1). */
    public static Zone pick(double r, double uNightmare, double uAbyss, double uDream) {
        if (uNightmare < nightmareChance(r)) return uAbyss < abyssShare(r) ? Zone.ABYSS : Zone.PARALYSIS;
        return uDream < 0.5 ? Zone.CLOUDGROVE : Zone.LAVENDER;
    }

    /** Ruído ~normal de desvio sigma -> uniforme [0,1). Aproximação logística da normal acumulada. */
    public static double toUniform(double noise, double sigma) {
        double x = noise / sigma;
        return 1.0 / (1.0 + Math.exp(-(0.07056 * x * x * x + 1.5976 * x)));
    }

    private static double clamp01(double v) { return v < 0 ? 0 : Math.min(v, 1); }
}
