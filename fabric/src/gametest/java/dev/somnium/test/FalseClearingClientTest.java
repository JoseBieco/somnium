package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.client.Hush;
import dev.somnium.falseawakening.FalseHeartBlockEntity;
import dev.somnium.falseawakening.Odd;
import dev.somnium.falseawakening.OddBlock;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** A Clareira falsa num mundo gerado pelo jogo: as fotos, e o silêncio que chega ao cliente. */
public class FalseClearingClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private BlockPos lawn;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create();
        try {
            for (String rule : new String[] {"send_command_feedback false", "spawn_mobs false", "advance_time false"}) world.getServer().runCommand("gamerule " + rule);
            client.getInput().pressKey(options -> options.keyToggleGui);
            client.runOnClient(c -> { c.options.renderDistance().set(8); c.options.broadcastOptions(); });
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var kind = StructureSite.structure(plane, "false_clearing");
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), new BlockPos(0, 100, 0), 100, false);
                if (found == null) throw new AssertionError("nenhuma Clareira falsa a até 100 regiões");
                lawn = ((ManorIslandPiece) plane.getChunk(found.getFirst()).getStartForStructure(kind.value()).getPieces().getFirst()).center();
            });
            shot("longe", 20, 16, 40, 0, 4, 0, 160);
            shot("chegada", 0, 1, 12, 0, 3, 0, 60);
            if (!client.computeOnClient(mc -> Hush.on(mc.player))) throw new AssertionError("o silêncio não chegou ao cliente");
            shot("carneiro", 4, 1, 8, 7, 2, 4, 30);
            world.getServer().runOnServer(server -> heart(server.getLevel(Somnium.INSOMNIA_PLANE)).fall(server.getPlayerList().getPlayers().getFirst()));
            client.waitTicks(70);
            client.takeScreenshot("falso_acordou");
            // No inventário só pode aparecer a Coragem: o Silêncio entregaria o truque.
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(dev.somnium.registry.SomniumEffects.COURAGE, 600));
            });
            client.waitTicks(10);
            client.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            client.waitTicks(5);
            if (!client.computeOnClient(mc -> Hush.on(mc.player))) throw new AssertionError("sem silêncio, a foto do inventário não prova nada");
            client.takeScreenshot("falso_inventario");
            client.runOnClient(mc -> mc.gui.setScreen(null));
            // Tudo certo e tudo errado, lado a lado, em cada canto e em cada hora.
            for (boolean wrong : new boolean[] {false, true}) {
                String tail = wrong ? "_errado" : "_certo";
                all(wrong);
                room("norte" + tail, 0, 0, 3, 0, 2.6, -4);
                room("oeste" + tail, 0, 2, 0, -4, 2, -2);
                room("leste" + tail, 0, -2.5, 0, 4, 1.6, 1);
                room("mesa" + tail, 0, -2.2, -3.5, -4, 2.3, -3.5);
                room("parede" + tail, 0, 0.6, -1.4, 0.4, 2.8, -4);
                room("cama" + tail, 0, 1.6, 1.4, 4, 1.4, 2.8);
                room("sul" + tail, 0, 1, -2, -2, 1.8, 4);
            }
            room("tarde", 1, 3, 3, -4, 2, -2);
            room("noite", 2, 3, 3, -4, 2, -2);
            shot("corredor", 0, -13, -16, 0, -11, -20, 30);
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    private FalseHeartBlockEntity heart(ServerLevel plane) { return (FalseHeartBlockEntity) plane.getBlockEntity(lawn.below()); }

    private void all(boolean wrong) {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            for (int room = 0; room < 3; room++) for (Odd odd : Odd.values()) for (BlockPos spot : odd.spots) {
                BlockPos pos = heart(plane).in(room, spot);
                plane.setBlock(pos, plane.getBlockState(pos).setValue(OddBlock.WRONG, wrong), 2 | 16);
            }
        });
    }

    private void room(String name, int room, double x, double z, double toX, double toY, double toZ) {
        shot(name, x, FalseHeartBlockEntity.FLOOR + 1, 10 - 10 * room + z, toX, FalseHeartBlockEntity.FLOOR + toY, 10 - 10 * room + toZ, 25);
    }

    /** As medidas contam do gramado sob o arco, com o sul do lado de quem chega. */
    private void shot(String name, double x, double y, double z, double toX, double toY, double toZ, int ticks) {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            Vec3 from = spot(plane, x, y, z), way = spot(plane, toX, toY, toZ).subtract(from.add(0, player.getEyeHeight(), 0));
            player.teleportTo(plane, from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
        });
        client.waitTicks(ticks);
        client.takeScreenshot("falso_" + name);
    }

    private Vec3 spot(ServerLevel plane, double x, double y, double z) {
        plane.getChunk(lawn);
        Vec3 origin = Vec3.atBottomCenterOf(lawn), east = Vec3.atLowerCornerOf(heart(plane).at(1, 0, 0).subtract(lawn)), south = Vec3.atLowerCornerOf(heart(plane).at(0, 0, 1).subtract(lawn));
        return origin.add(east.scale(x)).add(south.scale(z)).add(0, y, 0);
    }
}
