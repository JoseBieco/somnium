package dev.somnium.entity;

import java.util.OptionalDouble;

/** Para onde o Vagalume leva quem o segue. */
public final class FireflyGuide {
    public enum Target { PORTAL, STRUCTURE, NONE }

    static final double NEAR_PORTAL = 64, STRUCTURE_RANGE = 512;

    private FireflyGuide() {}

    /** As duas distâncias são medidas do jogador, na horizontal. */
    public static Target pick(double distanceToPortal, OptionalDouble distanceToStructure) {
        if (distanceToPortal >= NEAR_PORTAL) return Target.PORTAL;
        return distanceToStructure.isPresent() && distanceToStructure.getAsDouble() <= STRUCTURE_RANGE ? Target.STRUCTURE : Target.NONE;
    }
}
