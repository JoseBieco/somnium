package dev.somnium.neoforge.test.mixin;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O jogador de teste tem conexão falsa, que não negociou os canais do NeoForge; sem isto, o primeiro pacote do GeckoLib derruba o servidor. */
@Mixin(PlayerList.class)
abstract class MockPlayerMixin {
    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void somnium$channels(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        if (connection.channel() instanceof EmbeddedChannel) NetworkRegistry.configureMockConnection(connection);
    }
}
