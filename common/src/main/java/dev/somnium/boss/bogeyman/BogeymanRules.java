package dev.somnium.boss.bogeyman;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;

/** Os números e a ordem da luta com o Bicho-Papão. Não conhece o jogo, para ser testado sozinho. */
public final class BogeymanRules {
    /** De dentro de um esconderijo saem o Bote, do armário, o Puxão, da cama, e a Caixa-surpresa, do baú. */
    public enum Attack { LUNGE, SWEEP, HANDS, BREATH, GRAB, JACK, HANGERS, CEILING, SEEK }

    /** A luz do bloco nos pés que o fere de verdade. */
    public static final int LIT = 8;
    public static final double SWEEP_REACH = 5, HANGER_REACH = 14;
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
    public static int warning(Attack attack) {
        return switch (attack) {
            case SWEEP, CEILING -> 20;
            case HANGERS -> 24;
            case JACK -> 40;
            case SEEK -> 70; // e mais os 30 do Bote que o encerra
            default -> 30;
        };
    }

    public static float damage(Attack attack) {
        return switch (attack) {
            case LUNGE -> 8;
            case SWEEP, GRAB -> 6;
            case HANDS -> 5;
            case BREATH -> 0;
            case JACK -> 7;
            case HANGERS -> 4;
            case CEILING -> 9;
            case SEEK -> 12;
        };
    }

    public static boolean mustHide(int ticksOut, float lostSinceOut, float max) { return ticksOut >= OUT_TICKS || lostSinceOut >= max * PATIENCE; }

    /** Com Coragem, o que um jogador tira dele e o que leva. */
    public static float dealt(float damage, boolean brave) { return brave ? damage * 1.3F : damage; }

    public static float taken(float damage, boolean brave) { return brave ? damage * 0.8F : damage; }

    /** Quantas vezes o Esconde-esconde já deveria ter acontecido com esta vida. */
    public static int seeksDue(float health, float max) { return health <= max * 0.3F ? 2 : health <= max * 0.6F ? 1 : 0; }

    /** Qual ataque vem agora: o que serve e saiu há mais tempo, nunca o último. */
    public static final class Sequence {
        private final List<Attack> outside = new ArrayList<>(List.of(Attack.SWEEP, Attack.HANGERS, Attack.HANDS, Attack.CEILING, Attack.BREATH));
        private final List<Attack> exits = new ArrayList<>(List.of(Attack.LUNGE, Attack.GRAB, Attack.JACK));
        private @Nullable Attack last;

        /** Conta também os que saem dos esconderijos. */
        public Attack used(Attack attack) {
            last = attack;
            for (var line : List.of(outside, exits)) if (line.remove(attack)) line.add(attack);
            return attack;
        }

        /** Destas saídas, a que foi usada há mais tempo. */
        public Attack exit(Collection<Attack> open) { return exits.stream().filter(open::contains).findFirst().orElseThrow(); }

        /**
         * @param distance até o alvo, ou {@link Double#MAX_VALUE} se ele está fora do alcance
         * @param lights abajures acesos e luzes de jogador ao alcance do Sopro
         * @param allLit se os seis abajures estão acesos: apagá-los passa à frente de tudo
         */
        public @Nullable Attack next(double distance, boolean bedOpen, int lights, boolean allLit) {
            if (allLit && last != Attack.BREATH) return used(Attack.BREATH);
            for (Attack attack : outside) {
                boolean fits = attack != last && switch (attack) {
                    case SWEEP -> distance <= SWEEP_REACH;
                    case HANGERS -> distance <= HANGER_REACH;
                    case HANDS -> bedOpen;
                    case BREATH -> lights > 0;
                    default -> true;
                };
                if (fits) return used(attack);
            }
            return null;
        }
    }
}
