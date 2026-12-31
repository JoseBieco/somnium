package dev.somnium.boss.mirror;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Os números e a ordem da luta com O Duplo. Não conhece o jogo, para ser testado sozinho. */
public final class DoubleRules {
    public enum Attack { HAND, SHARDS, SWAP, CHARGE, GUARD, SHOT, SHADOW }

    /** Atrás da moldura, quanto do dano ele sente, e quanto volta a quem o golpeia por ela. */
    public static final float REFLECTED = 0.2F, RETURNED = 3;
    /** Tropeços até a Quebra. Um buraco no piso vale por todos. */
    public static final int STUMBLES = 2;
    public static final int DUEL_TICKS = 200, DAZE_TICKS = 30;
    private static final int HINT_TICKS = 400;
    /** Até onde os golpes dele sobem. Quem está mais alto não apanha, e por isso também não fere. */
    public static final double TOP = 5;
    /** Quem fica tão perto da moldura, por tanto tempo, chama a Mão. */
    public static final double NEAR = 2;
    public static final int LOITER = 40;
    /** Na Troca: quanto ela dura, e quanto a velocidade de quem ele guia muda por tick. */
    public static final int SWAP_TICKS = 200;
    public static final double DRAG = 0.045;
    public static final int PAUSE = 14, SHARDS_EVERY = 90, FIRST_SHARDS = 30;
    private static final float BASE_HEALTH = 600, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024;
    private static final float[] SWAPS = {0.6F, 0.3F};
    private static final int CHOICES = 2;

    private DoubleRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    /** @param used quantas Trocas já houve nesta luta */
    public static boolean isSwapDue(float health, float max, int used) { return used < SWAPS.length && health <= max * SWAPS[used]; }

    /** Quando um móvel brilha, contado do começo do reflexo: quem já quebrou o vidro uma vez só precisa de um lembrete. */
    public static int hint(int breaks) { return breaks == 0 ? HINT_TICKS : HINT_TICKS / 2; }

    /** Quantas rachaduras ele mostra, de 0 a 3. */
    public static int cracks(float health, float max) { return health > max * 0.75F ? 0 : health > max * 0.5F ? 1 : health > max * 0.25F ? 2 : 3; }

    /** Ticks entre o aviso e o efeito. */
    public static int warning(Attack attack) {
        return switch (attack) {
            case HAND, CHARGE -> 20;
            case SHARDS, SHOT -> 24;
            case SWAP -> 40;
            case GUARD -> 16;
            case SHADOW -> 30;
        };
    }

    public static float damage(Attack attack) {
        return switch (attack) {
            case HAND, GUARD, SHOT -> 5;
            case SHARDS -> 4;
            case SWAP -> 0;
            case CHARGE -> 7;
            case SHADOW -> 8;
        };
    }

    /** Qual ataque do duelo vem agora: sorteado entre os que saíram há mais tempo, nunca o último. */
    public static final class Sequence {
        private final List<Attack> line = new ArrayList<>(Arrays.asList(Attack.CHARGE, Attack.GUARD, Attack.SHADOW, Attack.SHOT));

        /** @param pick sorteia de 0 até o número dado, sem ele */
        public Attack next(IntUnaryOperator pick, Predicate<Attack> fits) {
            List<Attack> able = line.subList(0, line.size() - 1).stream().filter(fits).limit(CHOICES).toList();
            Attack next = able.get(pick.applyAsInt(able.size()));
            line.remove(next);
            line.add(next);
            return next;
        }
    }
}
