package dev.somnium.boss.waker;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Os números, o compasso e a ordem da luta com o Despertador. Não conhece o jogo, para ser testado sozinho. */
public final class WakerRules {
    /** A sesta não entra na fila: vem pela vida dele. */
    public enum Attack { HAMMER, SPRING, CUCKOO, HANDS, GEARS, HOURS, WIND, SNOOZE }

    /** Ticks entre um pulso e outro, e quanto se pode errar para cada lado. */
    public static final int PULSE = 20, FAST_PULSE = 15, WINDOW = 3;
    /** O Toque: de quanto em quanto tempo, quanto dura o aviso e quantos acordam alguém. */
    public static final int RING_EVERY = 500, RING_TICKS = 100, MARKS = 3, BELL_DELAY = 40;
    public static final int STUN_TICKS = 80, HASTE_TICKS = 100;
    /** De quantas em quantas horas batem as Badaladas: cada passo destes passa pelas doze. */
    public static final int[] STEPS = {1, 5, 7, 11};
    private static final float BASE_HEALTH = 300, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024, BONUS = 1.5F;
    /** Entre quantos dos que esperam há mais tempo se sorteia o próximo. */
    private static final int CHOICES = 3;

    private WakerRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    public static int pulse(float health, float max) { return health < max / 2 ? FAST_PULSE : PULSE; }

    public static boolean onBeat(int sincePulse, int period) { return sincePulse <= WINDOW || sincePulse >= period - WINDOW; }

    public static float dealt(float damage, boolean onBeat, boolean key) { return onBeat || key ? damage * BONUS : damage; }

    /** Quantas sestas já deveriam ter acontecido com esta vida. */
    public static int snoozesDue(float health, float max) { return health <= max / 4 ? 2 : health <= max / 2 ? 1 : 0; }

    /** Ticks entre o fim de um ataque e o começo do seguinte; ele ainda espera o pulso. */
    public static int pause(float health, float max) { return health < max / 2 ? 20 : 30; }

    /** Ticks entre o sinal e o efeito. */
    public static int warning(Attack attack) {
        return switch (attack) {
            case HAMMER, CUCKOO -> 20;
            case SPRING, GEARS -> 24;
            case HOURS -> 40;
            case WIND -> 60;
            default -> 30;
        };
    }

    public static float damage(Attack attack) {
        return switch (attack) {
            case HAMMER -> 6;
            case SPRING -> 7;
            case HANDS, CUCKOO -> 5;
            case GEARS, HOURS -> 4;
            default -> 0;
        };
    }

    /** Se um ponteiro que foi de um ângulo a outro, pelo lado curto, passou a menos de {@code margin} de um terceiro. Tudo em graus. */
    public static boolean swept(double from, double to, double at, double margin) {
        double turned = wrap(to - from), there = wrap(at - from);
        return turned >= 0 ? there >= -margin && there <= turned + margin : there <= margin && there >= turned - margin;
    }

    public static double wrap(double degrees) { return degrees - 360 * Math.floor((degrees + 180) / 360); }

    /** A hora, de 0 a 11, em que fica este ponto do piso. O norte é o doze. */
    public static int hour(double x, double z) { return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(x, -z)) / 30), 12); }

    public static int hourAt(int first, int step, int index) { return (first + step * index) % 12; }

    /** Qual ataque vem agora: sorteado entre os que saíram há mais tempo, nunca o último. */
    public static final class Sequence {
        private final List<Attack> line = new ArrayList<>(List.of(Attack.HAMMER, Attack.SPRING, Attack.CUCKOO, Attack.HANDS, Attack.GEARS, Attack.HOURS, Attack.WIND));

        /** @param pick sorteia de 0 até o número dado, sem ele */
        public Attack next(IntUnaryOperator pick) {
            Attack next = line.remove(pick.applyAsInt(CHOICES));
            line.add(next);
            return next;
        }
    }
}
