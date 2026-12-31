package dev.somnium.boss;

/** Os números do Tecelão Desperto. Não conhece o jogo, para ser testado sozinho. */
public final class AwakenedRules {
    /** Os pesadelos que ele toma dos outros, na ordem em que vêm. */
    public enum Borrow {
        DARK(0.85), BELLS(0.65), TIDE(0.45), TURN(0.3), ALLY(0.12);

        private final double at;

        Borrow(double at) { this.at = at; }
    }

    public static final int BORROW_TICKS = 240;
    /** Os sinos: descem, tocam, e então ferem todos. */
    public static final int BELLS_DOWN = 30, TOLL = 150, SILENCED_TICKS = 90;
    public static final float TOLL_DAMAGE = 10;
    /** O altar lava até tantos grãos: com o quinto a pessoa cochilaria, e aqui ninguém cochila. */
    public static final int FIRST_GRAINS = 2, MOST_GRAINS = 4;
    private static final float BASE_HEALTH = 430, PER_EXTRA_PLAYER = 0.5F, HEALTH_CAP = 1024;

    private AwakenedRules() {}

    public static float maxHealth(int players) { return Math.min(HEALTH_CAP, BASE_HEALTH * (1 + PER_EXTRA_PLAYER * Math.max(0, players - 1))); }

    /** Com {@code done} pesadelos já começados, um golpe só não leva a vida abaixo disto. */
    public static float floorOf(int done, float max) { return done < Borrow.values().length ? (float) (max * Borrow.values()[done].at) : 0; }

    public static boolean isDue(int done, float health, float max) { return done < Borrow.values().length && health <= floorOf(done, max); }

    /** Quantos já passaram para quem está com esta vida. O que ia começar, começa. */
    public static int done(float health, float max) {
        int done = 0;
        while (done < Borrow.values().length && health < floorOf(done, max)) done++;
        return done;
    }

    /** A vida dele depois da Volta. */
    public static float turnedBack(float now, float then, float max) { return Math.min(Math.max(now, then), Math.max(now, floorOf(Borrow.TURN.ordinal(), max))); }
}
