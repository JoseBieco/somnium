package dev.somnium.travel;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.Level;

/** Aviso que ensina o ritual a quem nunca foi ao Plano. */
public final class InsomniaHint {
    private InsomniaHint() {}

    public static void tick(ServerPlayer player) {
        int ticksSinceRest = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        boolean visited = SomniumSavedData.get(player.level().getServer()).returnPoint(player.getUUID()).isPresent();
        if (RitualRules.hintDue(player.level().dimension() == Level.OVERWORLD, ticksSinceRest, visited)) player.sendSystemMessage(Component.translatable("somnium_insomnia_plane.ritual.hint"));
    }
}
