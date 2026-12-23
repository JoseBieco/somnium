package dev.somnium.boss;

/** Um ataque do Tecelão, do sinal ao fim. Cada uso é um objeto novo. */
public interface WeaverAttack {
    /** Chamado durante o aviso, com 0 no primeiro tick. */
    void warn(NightmareWeaver boss, int tick);

    /** Chamado depois do aviso, com 0 no primeiro tick. Falso quando acabou. */
    boolean run(NightmareWeaver boss, int tick);

    /** Se o ataque leva o corpo do chefe. Os outros acontecem em plena órbita. */
    default boolean steers() { return false; }
}
