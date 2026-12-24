package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import dev.somnium.worldgen.structure.ManorStructure;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** O Casarão num mundo gerado pelo jogo: a busca que o mapa faz, e as fotos. */
public class ManorClientTest implements FabricClientGameTest {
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
                var manor = StructureSite.structure(plane, "wardrobe_manor");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(manor), new BlockPos(500, 100, 500), 100, false);
                System.out.println("MEDE busca do Casarão: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhum Casarão a até 100 regiões");
                StructureStart built = plane.getChunk(found.getFirst()).getStartForStructure(manor.value());
                house = (ManorIslandPiece) built.getPieces().getFirst();
            });
            shot("longe", 34, 24, 100, 25, 24, 30);
            shot("frente", 14, 9, 72, 27, 20, 30);
            shot("lado", 76, 30, 62, 24, 22, 24);
            shot("fundos", -22, 26, -20, 22, 22, 20);
            shot("hall", 30, 5, 36, 29, 6, 16);
            shot("corredor", 14, 10, 34, 14, 9, 10);
            shot("jantar", 17, 3, 35, 12, 2, 16);
            shot("galeria", 6, 12, 46, 30, 19, 40);
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    private void shot(String name, int x, int y, int z, int toX, int toY, int toZ) {
        world.getServer().runOnServer(server -> {
            Vec3 from = Vec3.atCenterOf(ManorStructure.at(house.center(), house.door(), x, y, z)), to = Vec3.atCenterOf(ManorStructure.at(house.center(), house.door(), toX, toY, toZ)), way = to.subtract(from);
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.SPECTATOR);
            player.teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
        });
        client.waitTicks(name.equals("longe") ? 240 : 50);
        client.takeScreenshot("casarao_" + name);
    }
}
