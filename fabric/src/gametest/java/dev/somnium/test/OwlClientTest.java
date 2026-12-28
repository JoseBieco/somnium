package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.boss.waker.DawnHubBlockEntity;
import dev.somnium.entity.PillowOwl;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** A Coruja no galho e no ombro, as pelúcias e o halo dos sinos: as fotos. */
public class OwlClientTest implements FabricClientGameTest {
    private static final BlockPos FLOOR = new BlockPos(0, 220, 900);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            for (String rule : new String[] {"spawn_mobs false", "send_command_feedback false"}) world.getServer().runCommand("gamerule " + rule);
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-14, 0, -14), FLOOR.offset(14, 0, 14))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
                for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-2, 1, 4), FLOOR.offset(2, 1, 5))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                owl(plane, -0.6, 2, 4.6).setYBodyRot(180);
                PillowOwl awake = owl(plane, 0.9, 2, 4.6);
                awake.startle(awake.position());
                awake.setYBodyRot(180);
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SURVIVAL);
                player.teleportTo(plane, FLOOR.getX() + 0.5, FLOOR.getY() + 1, FLOOR.getZ() + 1.5, Set.of(), 0, 0, true);
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(50);
            context.takeScreenshot("coruja_galho");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                PillowOwl mine = owl(player.level(), 0, 1, 0);
                mine.tame(player);
                if (!mine.setEntityOnShoulder(player)) throw new AssertionError("não coube no ombro");
            });
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(20);
            context.takeScreenshot("coruja_ombro");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var ram = SomniumEntities.SLEEPLESS_RAM.create(player.level(), EntitySpawnReason.COMMAND);
                ram.snapTo(player.getX() + 6, player.getY(), player.getZ() + 1);
                ram.setNoAi(true);
                player.level().addFreshEntity(ram);
            });
            context.waitTicks(8);
            context.takeScreenshot("coruja_aviso");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(20);
            context.takeScreenshot("coruja_costas");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                ServerLevel plane = player.level();
                player.setGameMode(GameType.SPECTATOR);
                Block[] plushes = {SomniumBlocks.WEAVER_PLUSH, SomniumBlocks.WAKER_PLUSH, SomniumBlocks.BOGEYMAN_PLUSH, SomniumBlocks.SENTINEL_PLUSH, SomniumBlocks.OWL_PLUSH, SomniumBlocks.MIST_RAM_PLUSH};
                for (int i = 0; i < plushes.length; i++) {
                    plane.setBlockAndUpdate(FLOOR.offset(-8 + i, 1, -8), SomniumBlocks.DREAM_PLANKS.defaultBlockState());
                    plane.setBlockAndUpdate(FLOOR.offset(-8 + i, 2, -8), plushes[i].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
                }
                player.teleportTo(plane, FLOOR.getX() - 5, FLOOR.getY() + 1.6, FLOOR.getZ() - 11.6, Set.of(), 0, 12, true);
                plane.setBlockAndUpdate(FLOOR.offset(8, 0, -30), SomniumBlocks.DAWN_HUB.defaultBlockState());
            });
            context.waitTicks(30);
            context.takeScreenshot("pelucias");
            // O Toque, só com o piso.
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                ServerLevel plane = player.level();
                BlockPos hub = FLOOR.offset(8, 0, -30);
                for (BlockPos pos : BlockPos.betweenClosed(hub.offset(-13, 0, -13), hub.offset(13, 0, 13))) if (!pos.equals(hub)) plane.setBlockAndUpdate(pos, SomniumBlocks.ENAMEL_BLOCK.defaultBlockState());
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 9999, 4, false, false));
                player.teleportTo(plane, hub.getX() + 0.5, hub.getY() + 1, hub.getZ() + 6.5, Set.of(), 180, 5, true);
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(10);
            for (int i = 0; i < 2; i++) {
                world.getServer().runOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    var hub = (DawnHubBlockEntity) player.level().getBlockEntity(FLOOR.offset(8, 0, -30));
                    hub.boss().parts().getFirst().hurtServer(player.level(), player.damageSources().playerAttack(player), 1);
                });
                context.waitTicks(20);
            }
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var boss = ((DawnHubBlockEntity) player.level().getBlockEntity(FLOOR.offset(8, 0, -30))).boss();
                boss.setPos(boss.center());
                boss.startRing();
            });
            context.waitTicks(30);
            context.takeScreenshot("toque_dois");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var boss = ((DawnHubBlockEntity) player.level().getBlockEntity(FLOOR.offset(8, 0, -30))).boss();
                boss.parts().getFirst().hurtServer(player.level(), player.damageSources().playerAttack(player), 1);
            });
            context.waitTicks(10);
            context.takeScreenshot("toque_um");
        }
    }

    private static PillowOwl owl(ServerLevel plane, double x, double y, double z) {
        PillowOwl owl = SomniumEntities.PILLOW_OWL.create(plane, EntitySpawnReason.COMMAND);
        owl.snapTo(FLOOR.getX() + 0.5 + x, FLOOR.getY() + y, FLOOR.getZ() + z, 180, 0);
        owl.setPersistenceRequired();
        plane.addFreshEntity(owl);
        return owl;
    }
}
