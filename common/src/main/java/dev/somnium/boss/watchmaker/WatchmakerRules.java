package dev.somnium.boss.watchmaker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Os números e a ordem da luta com o Relojoeiro Cego. Não conhece o jogo, para ser testado sozinho. */
public final class WatchmakerRules {
    public enum Attack { PINCER, HAMMER, SPRINGS, PENDULUM, GLASS, INSTANT, DRAWERS }

    /** Os três sinais do vitral. Cada um tem cor e desenho. */
    public enum Sign { SUN, MOON, EYE }

    /** A Volta vem a cada tantos ticks, avisa nos últimos, e desfaz outros tantos. */
    public static final int TURN_EVERY = 520, TURN_WARNING = 120, TURN_BACK = 100;
    /** Duas engrenagens quebradas no aviso travam a Volta. A vida delas cabe em dois golpes de diamante: em 120 ticks é preciso chegar a duas. */
    public static final int GEARS_TO_JAM = 2, JAM_TICKS = 80;
    public static final float GEAR_HEALTH = 14;
    /** Quanto do dano o Eco repete, o seu e o dele. */
    public static final float ECHO = 0.5F;
    /** Até onde os golpes dele sobem. Quem está mais alto não apanha, e por isso também não fere. */
    public static final double TOP = 5;
    public static final float OWN_BURST = 10;
    private static final float BASE_HEALTH = 680, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024;
    private static final int CHOICES = 3, SLICE = 30;
    /** Do aviso ao fim, com folga. */
    private static final int INSTANT_TICKS = 80, PENDULUM_TICKS = 150;

    private WatchmakerRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    /** Ticks entre o fim de um ataque e o aviso do seguinte. */
    public static int pause(float health, float max) { return isLate(health, max) ? 20 : 30; }

    /** Daqui em diante a Volta traz também um Eco dele. */
    public static boolean isLate(float health, float max) { return health < max / 2; }

    public static boolean isTurnComing(int tick) { return tick >= TURN_EVERY - TURN_WARNING; }

    public static boolean isTurnDue(int tick) { return tick >= TURN_EVERY; }

    /** Se este ataque pode começar agora. @param busy ainda há algo no chão, ou o Eco dele está atacando */
    public static boolean fits(Attack attack, int turnTick, boolean busy) {
        int left = TURN_EVERY - TURN_WARNING - turnTick;
        return switch (attack) {
            case INSTANT -> !busy && left > INSTANT_TICKS;
            case PENDULUM -> left > PENDULUM_TICKS;
            default -> true;
        };
    }

    /** Ticks entre o aviso e o efeito. */
    public static int warning(Attack attack) {
        return switch (attack) {
            case PINCER, DRAWERS -> 24;
            case HAMMER -> 16;
            case SPRINGS -> 30;
            case PENDULUM -> 40;
            case GLASS -> 50;
            case INSTANT -> 45;
        };
    }

    public static float damage(Attack attack) {
        return switch (attack) {
            case PINCER, GLASS -> 7;
            case HAMMER, INSTANT -> 6;
            case SPRINGS -> 4;
            case PENDULUM -> 8;
            case DRAWERS -> 5;
        };
    }

    /** O sinal da fatia do piso em que está quem fica a ({@code dx}, {@code dz}) do centro. */
    public static Sign sign(double dx, double dz) { return Sign.values()[Math.floorMod((int) Math.floor(Math.toDegrees(Math.atan2(dz, dx)) / SLICE), Sign.values().length)]; }

    /** Qual ataque vem agora: sorteado entre os que saíram há mais tempo, nunca o último. O Instante, que raro cabe, passa à frente quando está entre eles. */
    public static final class Sequence {
        private final List<Attack> line = new ArrayList<>(Arrays.asList(Attack.values()));

        /** @param pick sorteia de 0 até o número dado, sem ele */
        public Attack next(IntUnaryOperator pick, Predicate<Attack> fits) {
            List<Attack> able = line.subList(0, line.size() - 1).stream().filter(fits).limit(CHOICES).toList();
            Attack next = able.contains(Attack.INSTANT) ? Attack.INSTANT : able.get(pick.applyAsInt(able.size()));
            line.remove(next);
            line.add(next);
            return next;
        }
    }
}
