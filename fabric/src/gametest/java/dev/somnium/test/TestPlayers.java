package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Jogador de servidor com conexão falsa, em Sobrevivência. Quem usa precisa chamar {@link #leave}. */
final class TestPlayers {
    private TestPlayers() {}

    /** Guarda o que o servidor escreveu para ele. */
    static final class Listener extends ServerPlayer {
        final List<Component> heard = new ArrayList<>();

        Listener(ServerLevel level, GameProfile profile, ClientInformation information) { super(level.getServer(), level, profile, information); }

        @Override
        public void sendSystemMessage(Component message, boolean overlay) {
            heard.add(message);
            super.sendSystemMessage(message, overlay);
        }
    }

    static ServerPlayer join(GameTestHelper helper, Vec3 relative) { return join(helper, relative, UUID.randomUUID()); }

    static ServerPlayer join(GameTestHelper helper, Vec3 relative, UUID id) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "somnium-test"), false);
        var player = new Listener(level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(relative);
        player.teleportTo(level, pos.x, pos.y, pos.z, java.util.Set.of(), 0, 0, true);
        return player;
    }

    static List<Component> heard(ServerPlayer player) { return ((Listener) player).heard; }

    static void leave(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }
}
