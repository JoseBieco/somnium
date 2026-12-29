package dev.somnium.boss.sandman;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Os números e a ordem da luta com o João Pestana. Não conhece o jogo, para ser testado sozinho. */
public final class SandmanRules {
    /** Soterrar não entra na fila: vem pela vida dele. */
    public enum Attack { HANDFUL, LUNGE, SPIN, CASTLES, TIDE, WHIRL, SHEEP, LULLABY, BURY }

    /** O quinto grão derruba. Com 3 ou mais, lavar o rosto rende Olhos Limpos. */
    public static final int NAP_GRAINS = 5, CLEAR_GRAINS = 3, CLEAR_SIGHT_GRAINS = 4;
    public static final int NAP_TICKS = 60, CLEAR_TICKS = 200, HELMET_TICKS = 200, FOUNTAIN_TICKS = 400, SPIRE_TICKS = 200;
    /** Quanto antes os avisos do chão aparecem para quem tem os olhos limpos. */
    public static final int EARLY = 10;
    public static final int TORN_TICKS = 60, HUSHED_TICKS = 40, HUSH_HITS = 3;
    public static final int DIG_TICKS = 30, SHOVEL_TICKS = 10;
    public static final float NAP_DAMAGE = 8;
    /** Do meio do pátio a cada fonte, em cada eixo; e a que distância do alvo a Maré exige um lugar alto. */
    public static final int FOUNTAIN = 8;
    public static final double HIGH_REACH = 10;
    /** Até onde os golpes dele sobem. Quem está mais alto não apanha, e por isso também não fere. */
    public static final double TOP = 5;
    /** No Difícil, o jogo aumenta o que o jogador recebe de um monstro. */
    private static final float HARD = 1.5F;
    private static final float BASE_HEALTH = 680, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024, BONUS = 1.5F;
    private static final int CHOICES = 3;

    private SandmanRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    public static float scale(boolean hard) { return hard ? HARD : 1; }

    public static float dealt(float damage, boolean clear) { return clear ? damage * BONUS : damage; }

    /** Quantas vezes ele já deveria ter soterrado as fontes com esta vida. */
    public static int buriesDue(float health, float max) { return health <= max * 0.3F ? 2 : health <= max * 0.6F ? 1 : 0; }

    /** Ticks entre o fim de um ataque e o aviso do seguinte. */
    public static int pause(float health, float max) { return health < max / 2 ? 20 : 30; }

    /** Ticks entre o aviso e o efeito. */
    public static int warning(Attack attack) {
        return switch (attack) {
            case HANDFUL, LUNGE -> 20;
            case SPIN -> 24;
            case TIDE -> 50;
            case BURY -> 40;
            default -> 30;
        };
    }

    public static float damage(Attack attack) {
        return switch (attack) {
            case HANDFUL -> 3;
            case LUNGE -> 7;
            case SPIN, SHEEP -> 4;
            case CASTLES, TIDE -> 5;
            case WHIRL -> 6;
            default -> 0;
        };
    }

    /** Se quem olha para {@code yaw} tem de frente algo que está a ({@code dx}, {@code dz}) dele. */
    public static boolean isFacing(float yaw, double dx, double dz) {
        double angle = Math.toRadians(yaw);
        return -Math.sin(angle) * dx + Math.cos(angle) * dz > 0;
    }

    /** Qual ataque vem agora: sorteado entre os que saíram há mais tempo, nunca o último. */
    public static final class Sequence {
        private final List<Attack> line = new ArrayList<>(List.of(Attack.HANDFUL, Attack.LUNGE, Attack.CASTLES, Attack.SPIN, Attack.WHIRL, Attack.TIDE, Attack.SHEEP, Attack.LULLABY));

        /** @param pick sorteia de 0 até o número dado, sem ele */
        public Attack next(IntUnaryOperator pick) {
            Attack next = line.remove(pick.applyAsInt(CHOICES));
            line.add(next);
            return next;
        }
    }
}
