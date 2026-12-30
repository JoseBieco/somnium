package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** Fotos da Casa do Lago, num mundo de verdade. Fora da suíte. */
public class MirrorHouseClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private ManorIslandPiece house;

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
                var kind = StructureSite.structure(plane, "mirror_house");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), new BlockPos(0, 100, 0), 100, false);
                System.out.println("MEDE busca da Casa: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhuma Casa a até 100 regiões");
                house = (ManorIslandPiece) plane.getChunk(found.getFirst()).getStartForStructure(kind.value()).getPieces().getFirst();
            });
            shot("longe", 40, 26, 62, 0, 4, 0);
            shot("frente", 14, 14, 48, 0, 10, 0);
            shot("costas", -40, 16, -38, 0, 10, 0);
            shot("reflexo", -26, -24, 12, 4, -12, 2);
            shot("pier", 0, 4, 32, 0, 8, 14);
            shot("sala", -9, 5, 11, 5, 6, -8);
            shot("sotao", 0, 18, 12, 0, 19, -12);
            shot("mergulho", 19, 1, 8, 6, 1, 0);
            shot("avesso", 12, -3, 20, -4, -3, -4);
            shot("varanda", -10, -10, 19, 6, -9, 14);
            shot("espelho", 0, -10, 12, 0, -7, -4);
            shot("casas", 28, -3, 26, 0, -14, 4);
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    private BlockPos at(int x, int y, int z) { return dev.somnium.worldgen.structure.MirrorHouseStructure.at(house.center(), house.door(), x, y, z); }

    private void look(net.minecraft.server.level.ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level().getServer().getLevel(Somnium.INSOMNIA_PLANE), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
    }

    private void shot(String name, int x, int y, int z, int toX, int toY, int toZ) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.SPECTATOR);
            look(player, Vec3.atBottomCenterOf(at(x, y, z)), Vec3.atCenterOf(at(toX, toY, toZ)));
        });
        client.waitTicks(name.equals("longe") ? 240 : 50);
        client.takeScreenshot("casa_" + name);
    }
}
