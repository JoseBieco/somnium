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

/** Fotos da Catedral Parada, num mundo de verdade. Fora da suíte. */
public class CathedralClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private ManorIslandPiece cathedral;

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
                var kind = StructureSite.structure(plane, "still_cathedral");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), new BlockPos(0, 100, 0), 100, false);
                System.out.println("MEDE busca da Catedral: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhuma Catedral a até 100 regiões");
                cathedral = (ManorIslandPiece) plane.getChunk(found.getFirst()).getStartForStructure(kind.value()).getPieces().getFirst();
            });
            shot("longe", 26, 44, 76, 0, 28, 0);
            shot("frente", 18, 30, 50, -2, 27, 0);
            shot("lado", 62, 34, 14, 0, 26, -4);
            shot("costas", -30, 40, -62, 0, 34, -14);
            shot("adro", -3, 2, 31, 2, 16, 10);
            shot("nave", 0, 2, 12, 0, 14, -18);
            shot("subida", 2, 2, -22, 0, 20, 4);
            shot("destrocos", -7, 24, -12, 2, 20, 6);
            shot("campanario", -19, 30, 8, -6, 33, 17);
            shot("patamar", -14, 32, 18, 0, 37, 4);
            shot("rosacea", 0, 36, 10, 0, 40, -14);
            shot("cripta", 0, -5, -15, -5, -5, -23);
            shot("oficina", 13, 2, -2, 21, 3, -9);
            shot("oficina2", 13, 3, -9, 22, 2, -4);
            shot("campanario2", -14, 31, 11, -21, 30, 5);
            shot("gaveta", 0, 36, -16, 0, 35, -22);
            shot("pombos", -1, 3, 18, -9, 6, 25);
            shot("vista", -5, 24, -17, 4, 8, 4);
            music();
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    private BlockPos at(int x, int y, int z) { return dev.somnium.worldgen.structure.CathedralStructure.at(cathedral.center(), cathedral.door(), x, y, z); }

    /** No adro, a música do Abismo; em qualquer cômodo, o tique-taque que não completa. */
    private void music() {
        var log = new StringBuilder();
        for (int[] at : new int[][] {{0, 60, 80}, {0, 1, 8}, {0, -5, -18}, {18, 2, -6}, {-19, 30, 8}, {0, 36, 9}, {0, 36, 0}}) {
            world.getServer().runOnServer(server -> look(server.getPlayerList().getPlayers().getFirst(), Vec3.atBottomCenterOf(at(at[0], at[1], at[2])), Vec3.atCenterOf(at(0, 20, 0))));
            client.waitTicks(60);
            log.append(client.<String, RuntimeException>computeOnClient(mc -> { var music = mc.getSituationalMusic(); return music == null ? "nada" : music.sound().value().location().getPath(); })).append(' ');
        }
        System.out.println("MEDE música: " + log);
        if (!log.toString().matches("(?!music.still_cathedral)\\S+ (music.still_cathedral ){6}")) throw new AssertionError("música: " + log);
    }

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
        client.takeScreenshot("catedral_" + name);
    }
}
