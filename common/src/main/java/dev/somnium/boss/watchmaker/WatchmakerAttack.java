package dev.somnium.boss.watchmaker;

import net.minecraft.server.level.ServerLevel;

/** Um ataque do Relojoeiro, do aviso ao fim. Um objeto por uso. O Eco dele usa os mesmos: por isso quem se move e aparece é {@link Watchmaker#body()}. */
public interface WatchmakerAttack {
    /** O gesto, o som e o aviso no chão, até o efeito; {@code tick} começa em 0. */
    void warn(Watchmaker boss, ServerLevel level, int tick);

    /** @return se continua no próximo tick */
    boolean run(Watchmaker boss, ServerLevel level, int tick);

    /** Sempre chamado no fim, também se o ataque foi interrompido. */
    default void stop(Watchmaker boss) {}
}
