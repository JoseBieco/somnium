package dev.somnium.entity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Até que distância, em blocos, se ouve quem anda. Quebrar e colocar bloco valem sempre {@link #LOUD}. */
public final class NoiseRules {
    public static final double LOUD = 12, WALK = 6;

    /** Subida por tick acima da qual é um pulo, e não um degrau. */
    private static final double JUMP = 0.2;

    private NoiseRules() {}

    /** O barulho que este jogador faz agora ao andar. */
    public static double radius(Player player) {
        Vec3 step = player.getKnownMovement();
        boolean moving = step.lengthSqr() > 1.0E-4;
        return radius(player.isShiftKeyDown(), moving, player.isSprinting() && moving || step.y > JUMP && !player.onGround());
    }

    /** {@code loud} é correr ou pular. */
    public static double radius(boolean sneaking, boolean moving, boolean loud) { return sneaking ? 0 : loud ? LOUD : moving ? WALK : 0; }
}
