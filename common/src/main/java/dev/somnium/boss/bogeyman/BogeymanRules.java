package dev.somnium.boss.bogeyman;

import org.jspecify.annotations.Nullable;

/** Os números e a ordem da luta com o Bicho-Papão. Não conhece o jogo, para ser testado sozinho. */
public final class BogeymanRules {
    public enum Attack { LUNGE, SWEEP, HANDS, BREATH }

    /** A luz do bloco nos pés que o fere de verdade. */
    public static final int LIT = 8;
    public static final double SWEEP_REACH = 5;
    private static final float BASE_HEALTH = 400, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024; // o teto é do atributo do jogo
    private static final float DARK = 0.2F;
    private static final double PATIENCE = 0.15; // em double: 400 × 0,15F passa de 60
    private static final int OUT_TICKS = 160;

    private BogeymanRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    /** Quanto do dano passa. No escuro, flecha não vale: de cima de uma torre de blocos a luta seria de graça. */
    public static float damageFactor(int blockLight, boolean hidden, boolean stunned, boolean projectile) {
        if (hidden) return 0;
        return stunned || blockLight >= LIT ? 1 : projectile ? 0 : DARK;
    }

    /** Ticks entre o começo de um ataque e o do seguinte. */
    public static int interval(float health, float max, boolean allShut) { return allShut ? 40 : health < max / 2 ? 50 : 70; }

    /** Ticks entre o sinal e o efeito. */
    public static int warning(Attack attack) { return attack == Attack.SWEEP ? 20 : 30; }

    public static float damage(Attack attack) {
        return switch (attack) {
            case LUNGE -> 8;
            case SWEEP -> 6;
            case HANDS -> 5;
            case BREATH -> 0;
        };
    }

    public static boolean mustHide(int ticksOut, float lostSinceOut, float max) { return ticksOut >= OUT_TICKS || lostSinceOut >= max * PATIENCE; }

    /** Qual ataque vem agora. O que não serve no momento cede a vez ao seguinte. */
    public static final class Sequence {
        private static final Attack[] OUTSIDE = {Attack.SWEEP, Attack.HANDS, Attack.SWEEP, Attack.BREATH};
        private int turn;

        /** @param lights abajures acesos e luzes de jogador ao alcance do Sopro */
        public @Nullable Attack next(boolean hidden, double distance, boolean bedOpen, int lights) {
            if (hidden) return Attack.LUNGE;
            for (int i = 0; i < OUTSIDE.length; i++) {
                Attack attack = OUTSIDE[turn++ % OUTSIDE.length];
                boolean fits = switch (attack) {
                    case SWEEP -> distance <= SWEEP_REACH;
                    case HANDS -> bedOpen;
                    default -> lights > 0;
                };
                if (fits) return attack;
            }
            return null;
        }
    }
}
