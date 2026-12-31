package dev.somnium.test;

import dev.somnium.boss.waker.DawnHubBlockEntity;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.boss.waker.WakerRules.Attack;
import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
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

/** Fotos do Castelo de Areia, num mundo de verdade. Fora da suíte. */
public class SandCastleClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private ManorIslandPiece castle;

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
                var kind = StructureSite.structure(plane, "sand_castle");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), new BlockPos(0, 100, 0), 100, false);
                System.out.println("MEDE busca do Castelo: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhum Castelo a até 100 regiões");
                castle = (ManorIslandPiece) plane.getChunk(found.getFirst()).getStartForStructure(kind.value()).getPieces().getFirst();
            });
            music();
            shot("longe", 34, 40, 72, 0, 14, -4);
            shot("frente", 14, 9, 44, 0, 13, 0);
            shot("lado", 60, 30, 10, 0, 14, -8);
            shot("costas", -34, 26, -62, 0, 18, -20);
            shot("portao", 0, 2, 17, -8, 3, 13);
            shot("baldes", -8, 3, 16, -14, 4, 9);
            shot("balde", -11, 1, 12, -15, 2, 13);
            shot("galeria", -12, 2, -3, -13, 8, -12);
            shot("teto", -12, 1, -7, -10, 9, -9);
            shot("praia", -8, 3, 38, -2, 3, 22);
            shot("escorregador", 9, 5, -43, 12, 5, -28);
            shot("patio", 0, 15, -6, 0, 14, 14);
            shot("deposito", 0, 2, 7, 3, 3, -5);
            shot("concha", 0, 2, -25, -4, 6, -31);
            shot("sacada", 0, 30, -21, 0, 13, 2);
            shot("terraco", -6, 14, -20, 2, 15, -12);
            shot("descida", -14, 24, -20, 0, 18, -31);
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                BlockPos pail = at(3, 13, 13); // o do pátio se fecharia sozinho
                plane.setBlockAndUpdate(pail, plane.getBlockState(at(0, 13, 14)).setValue(dev.somnium.block.SandPailBlock.OPEN, true));
                var south = castle.door().rotate(net.minecraft.core.Direction.NORTH);
                plane.setBlockAndUpdate(at(-4, 13, 12), SomniumBlocks.SANDMAN_PLUSH.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, south));
                plane.setBlockAndUpdate(at(-3, 13, 12), SomniumBlocks.SANDMAN_NIGHTCAP.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, south));
                var parasol = SomniumBlocks.PAINTED_PARASOL.defaultBlockState().setValue(dev.somnium.block.ParasolBlock.DREAM, 1);
                plane.setBlock(at(8, 13, 12), parasol, 2);
                plane.setBlock(at(8, 14, 12), parasol.setValue(dev.somnium.block.ParasolBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                var stand = new net.minecraft.world.entity.decoration.ArmorStand(plane, at(-6, 13, 12).getX() + 0.5, at(-6, 13, 12).getY(), at(-6, 13, 12).getZ() + 0.5);
                stand.setYRot(south.toYRot());
                stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(SomniumBlocks.SANDMAN_NIGHTCAP));
                plane.addFreshEntity(stand);
            });
            shot("premios", 0, 14, 7, 0, 13, 13);
            shot("chapeu", -5, 13, 9, -5, 14, 12);
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                int strays = 0;
                for (int x = -26; x <= 26; x++) for (int z = -41; z <= 25; z++) for (int y = 1; y < 50; y++) if (plane.getBlockState(at(x, y, z)).is(SomniumBlocks.DENSE_CLOUD)) strays++;
                if (strays > 0) throw new AssertionError(strays + " nuvens soltas dentro do castelo");
            });
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    /** O tema vale nas salas e no alto da concha, e não na praia de longe. */
    private void music() {
        var log = new StringBuilder();
        for (int[] at : new int[][] {{0, 2, 80}, {0, 1, 17}, {-14, 1, 8}, {-12, 1, -8}, {0, 1, -5}, {0, 2, -25}, {0, 30, -21}, {0, 13, 8}}) {
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SPECTATOR);
                look(player, Vec3.atBottomCenterOf(at(at[0], at[1], at[2])), Vec3.atCenterOf(at(0, 14, 0)));
            });
            client.waitTicks(60);
            String heard = client.computeOnClient(mc -> { var music = mc.getSituationalMusic(); return music == null ? "nada" : music.sound().value().location().getPath(); });
            log.append(heard).append(' ');
        }
        if (!log.toString().matches("(?!music.sand_castle)\\S+ (music.sand_castle ){7}")) throw new AssertionError("música: " + log);
    }

    private BlockPos at(int x, int y, int z) { return dev.somnium.worldgen.structure.SandCastleStructure.at(castle.center(), castle.door(), x, y, z); }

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
        client.takeScreenshot("castelo_" + name);
    }
}
