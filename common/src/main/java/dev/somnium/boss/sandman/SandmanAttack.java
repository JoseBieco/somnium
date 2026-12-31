package dev.somnium.boss.sandman;

import net.minecraft.server.level.ServerLevel;

/** Um ataque do João Pestana, do aviso ao fim. Um objeto por uso. */
public interface SandmanAttack {
    /** O aviso no chão, até o efeito. Quem tem os olhos limpos o vê antes: aí {@code tick} é negativo. */
    default void mark(Sandman boss, ServerLevel level, int tick) {}

    /** O gesto e o som, até o efeito; {@code tick} começa em 0. */
    void warn(Sandman boss, ServerLevel level, int tick);

    /** @return se continua no próximo tick */
    boolean run(Sandman boss, ServerLevel level, int tick);

    /** Sempre chamado no fim, também se o ataque foi interrompido. */
    default void stop(Sandman boss) {}
}
