package dev.somnium.boss.waker;

import net.minecraft.server.level.ServerLevel;

/** Um ataque do Despertador, do aviso ao fim. Um objeto por uso. */
public interface WakerAttack {
    /** Antes do efeito; {@code tick} começa em 0. */
    default void warn(Waker boss, ServerLevel level, int tick) {}

    /** @return se continua no próximo tick */
    boolean run(Waker boss, ServerLevel level, int tick);

    /** Sempre chamado no fim, também se o ataque foi interrompido. */
    default void stop(Waker boss) {}
}
