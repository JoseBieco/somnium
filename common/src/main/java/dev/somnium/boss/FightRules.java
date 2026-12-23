package dev.somnium.boss;

import java.util.EnumMap;
import java.util.Map;

/** Os números e a ordem da luta com o Tecelão. Não conhece o jogo, para ser testado sozinho. */
public final class FightRules {
    public enum Attack { NEEDLES, WEB, DIVE, CLONES, CALL, INVERSION, POCKETS, SPIRAL }

    private static final float BASE_HEALTH = 350, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024; // o teto é do atributo do jogo
    private static final double SECOND_PHASE = 0.65, THIRD_PHASE = 0.3; // em double: 350 × 0,65F não dá 227,5
    private static final Attack[] COMMON = {Attack.NEEDLES, Attack.WEB, Attack.NEEDLES, Attack.WEB, Attack.DIVE};
    private static final int ATTACKS_PER_SPIRAL = 3;

    private FightRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    public static int phase(float health, float max) { return health > floorOf(1, max) ? 1 : health > floorOf(2, max) ? 2 : 3; }

    /** Um golpe só não leva a vida abaixo disto. */
    public static float floorOf(int phase, float max) { return (float) (phase == 1 ? max * SECOND_PHASE : phase == 2 ? max * THIRD_PHASE : 0); }

    /** Ticks entre o começo de um ataque e o do seguinte. */
    public static int interval(int phase) { return phase == 1 ? 90 : phase == 2 ? 70 : 56; }

    /** Ticks entre o sinal e o efeito. */
    public static int warning(Attack attack) {
        return switch (attack) {
            case NEEDLES -> 16;
            case WEB -> 30;
            case DIVE, INVERSION, SPIRAL -> 24;
            case CLONES, CALL, POCKETS -> 20;
        };
    }

    private static int cooldown(Attack attack) {
        return switch (attack) {
            case CLONES -> 440;
            case CALL -> 600;
            case INVERSION -> 360;
            case POCKETS -> 300;
            default -> 0;
        };
    }

    /** Qual ataque vem agora. Os que têm recarga passam na frente dos comuns quando ficam prontos. */
    public static final class Sequence {
        private final Map<Attack, Integer> elapsed = new EnumMap<>(Attack.class);
        private int common, sinceSpiral;

        public Attack next(int phase, boolean clonesOut) {
            if (phase == 3 && sinceSpiral == ATTACKS_PER_SPIRAL) {
                sinceSpiral = 0;
                return Attack.SPIRAL;
            }
            if (phase == 3) sinceSpiral++;
            Attack special = phase == 1 ? null : phase == 2 ? longestReady(Attack.CLONES, Attack.CALL) : longestReady(Attack.INVERSION, Attack.POCKETS);
            if (special != null) {
                elapsed.put(special, 0);
                return special;
            }
            Attack attack = COMMON[common++ % COMMON.length];
            return attack == Attack.DIVE && clonesOut ? Attack.NEEDLES : attack; // só o verdadeiro mergulharia
        }

        private Attack longestReady(Attack a, Attack b) {
            int waitA = waiting(a), waitB = waiting(b);
            return waitA < 0 && waitB < 0 ? null : waitA >= waitB ? a : b;
        }

        /** Há quantos ticks está pronto, ou negativo. */
        private int waiting(Attack attack) { return elapsed.containsKey(attack) ? elapsed.get(attack) - cooldown(attack) : Integer.MAX_VALUE; }

        public void tick() { elapsed.replaceAll((attack, ticks) -> ticks + 1); }
    }
}
