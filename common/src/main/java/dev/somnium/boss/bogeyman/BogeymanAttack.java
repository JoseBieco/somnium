package dev.somnium.boss.bogeyman;

/** Um ataque do Bicho-Papão, do sinal ao fim. Cada uso é um objeto novo. */
public interface BogeymanAttack {
    /** Chamado durante o aviso, com 0 no primeiro tick. */
    void warn(Bogeyman boss, int tick);

    /** Chamado depois do aviso, com 0 no primeiro tick. Falso quando acabou. */
    boolean run(Bogeyman boss, int tick);

    /** Chamado uma vez quando acaba, seja como for: desfaz o que ficou no quarto. */
    default void stop(Bogeyman boss) {}
}
