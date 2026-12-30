package dev.somnium.boss.mirror;

import net.minecraft.server.level.ServerLevel;

/** Um ataque do Duplo, do aviso ao fim. Um objeto por uso. */
public interface DoubleAttack {
    /** O gesto, o som e o aviso, até o efeito; {@code tick} começa em 0. */
    void warn(TheDouble boss, ServerLevel level, int tick);

    /** @return se continua no próximo tick */
    boolean run(TheDouble boss, ServerLevel level, int tick);

    /** Sempre chamado no fim, também se o ataque foi interrompido. */
    default void stop(TheDouble boss) {}
}
