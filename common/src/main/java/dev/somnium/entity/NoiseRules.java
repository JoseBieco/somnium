package dev.somnium.entity;

/** Até que distância, em blocos, se ouve quem anda. Quebrar e colocar bloco valem sempre {@link #LOUD}. */
public final class NoiseRules {
    public static final double LOUD = 12, WALK = 6;

    private NoiseRules() {}

    /** {@code loud} é correr ou pular. */
    public static double radius(boolean sneaking, boolean moving, boolean loud) { return sneaking ? 0 : loud ? LOUD : moving ? WALK : 0; }
}
