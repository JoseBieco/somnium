package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.entity.MistRam;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O Carneiro que voltou com 2 de vida: fecha e reabre um mundo de verdade. Não faz parte da suíte. */
public class RamReopenMeasure implements FabricClientGameTest {
    private static final BlockPos FLAT = new BlockPos(200, 220, 200), WILD = new BlockPos(420, 0, 40);

    @Override
    public void runTest(ClientGameTestContext context) {
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            visit(world);
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                for (BlockPos pos : BlockPos.betweenClosed(FLAT.offset(-6, 0, -6), FLAT.offset(6, 0, 6))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
                spawn(plane, FLAT.above());
                for (int i = 0; i < 6; i++) spawn(plane, plane.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WILD.offset(i * 3, 0, 0)));
            });
            context.waitTicks(100);
            report(world, "antes de fechar");
        }
        for (int i = 1; i <= 2; i++) try (TestSingleplayerContext world = save.open()) {
            report(world, "logo ao abrir " + i);
            visit(world);
            context.waitTicks(100);
            report(world, "5 s depois de abrir " + i);
        }
    }

    private static void visit(TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            player.teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), 310, 230, 120, java.util.Set.of(), 0, 0, true);
        });
    }

    private static void spawn(ServerLevel plane, BlockPos at) {
        MistRam ram = SomniumEntities.MIST_RAM.create(plane, EntitySpawnReason.COMMAND);
        ram.snapTo(Vec3.atBottomCenterOf(at));
        plane.addFreshEntity(ram);
    }

    private static void report(TestSingleplayerContext world, String when) {
        world.getServer().runOnServer(server -> {
            var text = new StringBuilder();
            for (MistRam ram : server.getLevel(Somnium.INSOMNIA_PLANE).getEntitiesOfClass(MistRam.class, new AABB(100, -64, -60, 520, 320, 300))) text.append(ram.getHealth()).append('/').append(ram.getMaxHealth()).append(" y").append(Math.round(ram.getY())).append(" queda ").append(Math.round(ram.fallDistance)).append(" por ").append(ram.getLastDamageSource() == null ? "-" : ram.getLastDamageSource().getMsgId()).append("; ");
            System.out.println("MEDE " + when + ": " + text);
        });
    }
}
