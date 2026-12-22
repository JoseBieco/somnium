package dev.somnium.entity;

import net.minecraft.world.phys.Vec3;

/** O cone de visão que congela a Sentinela. */
public final class GazeRules {
    public static final double RANGE = 32, HALF_ANGLE = 35;
    private static final double MIN_COS = Math.cos(Math.toRadians(HALF_ANGLE));

    private GazeRules() {}

    /** {@code look} é a direção do olhar, de comprimento 1. Não considera blocos no caminho. */
    public static boolean isSeen(Vec3 eye, Vec3 look, Vec3 point) {
        Vec3 way = point.subtract(eye);
        double distance = way.length();
        return distance <= RANGE && way.dot(look) >= MIN_COS * distance;
    }
}
