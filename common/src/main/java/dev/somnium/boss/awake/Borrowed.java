package dev.somnium.boss.awake;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.watchmaker.Memory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Um pesadelo que o Tecelão Desperto toma de outro chefe: a regra que quem luta já conhece, sem o chefe dela. */
public interface Borrowed {
    void tick(NightmareWeaver boss, ServerLevel level, int tick);

    /** Acabou, por qualquer motivo. Também com ele morto ou fora do mundo. */
    default void stop(NightmareWeaver boss, ServerLevel level) {}

    /** O único ataque que ele usa enquanto isto dura, se for um só. */
    default @Nullable Attack only() { return null; }

    /** Se um golpe agora o fere. */
    default boolean isOpen(NightmareWeaver boss) { return true; }

    default void hurt(ServerPlayer by, Memory.Blow blow) {}

    /** Quebraram uma das peças. */
    default void broke(NightmareWeaver boss, ServerLevel level) {}
}
