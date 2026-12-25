package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.entity.MistRam;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** O Carneiro conduzido pelo teclado: velocidade, pulo, vãos de 12 blocos e o jogo fechado com alguém montado. */
public class RamClientTest implements FabricClientGameTest {
    private static final BlockPos RUNWAY = new BlockPos(0, 220, 600);
    private static final int LENGTH = 40, GAP = 12, TRIES = 20, SETTLE = 4;

    @Override
    public void runTest(ClientGameTestContext context) {
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        Vec3 left;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            world.getServer().runOnServer(server -> prepare(server.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(60);
            ride(context, world);
            left = context.computeOnClient(mc -> mc.player.getVehicle().position());
        }
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(40);
            String back = context.computeOnClient(mc -> mc.player.getVehicle() instanceof MistRam ram ? ram.getHealth() + "/" + ram.getMaxHealth() + " " + ram.isSaddled() + " a " + Math.round(ram.position().distanceTo(left)) : "a pé");
            System.out.println("MEDE reaberto montado: " + back);
            if (!back.equals("20.0/20.0 true a 0")) throw new AssertionError("voltou " + back);
            photos(context, world);
        }
    }

    /** De lado: selado, tosado e conduzido por alguém. */
    private static void photos(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var plane = player.level();
            var ram = (MistRam) player.getVehicle();
            player.stopRiding();
            player.setGameMode(GameType.SPECTATOR);
            ram.setNoAi(true);
            for (int i = 0; i < 2; i++) {
                MistRam other = SomniumEntities.MIST_RAM.create(plane, EntitySpawnReason.COMMAND);
                other.snapTo(RUNWAY.getX() + 0.5, RUNWAY.getY() + 1, RUNWAY.getZ() + 9 + i * 3, 0, 0);
                other.trust(player);
                other.setNoAi(true);
                other.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(SomniumItems.CLOUD_SADDLE));
                if (i == 1) other.shear(plane, net.minecraft.sounds.SoundSource.PLAYERS, new ItemStack(net.minecraft.world.item.Items.SHEARS));
                plane.addFreshEntity(other);
                other.setYBodyRot(0);
                other.setYHeadRot(0);
            }
            player.teleportTo(plane, RUNWAY.getX() - 3.6, RUNWAY.getY() + 2, RUNWAY.getZ() + 11, Set.of(), -90, 25, true);
        });
        context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        context.waitTicks(30);
        context.takeScreenshot("carneiro_sela");
    }

    /** Duas pistas no alto do Plano, com um vão entre elas, e o Carneiro selado na primeira. */
    static void prepare(ServerPlayer player) {
        ServerLevel plane = player.level().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        player.level().getServer().getCommands().performPrefixedCommand(player.level().getServer().createCommandSourceStack(), "gamerule spawn_mobs false");
        for (int z = 0; z < LENGTH * 2 + GAP; z++) for (int x = -4; x <= 4; x++) if (z < LENGTH || z >= LENGTH + GAP) plane.setBlockAndUpdate(RUNWAY.offset(x, 0, z), SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(plane, RUNWAY.getX() + 2, RUNWAY.getY() + 1, RUNWAY.getZ() + 2, Set.of(), 0, 10, true);
        MistRam ram = SomniumEntities.MIST_RAM.create(plane, EntitySpawnReason.COMMAND);
        ram.snapTo(RUNWAY.getX() + 0.5, RUNWAY.getY() + 1, RUNWAY.getZ() + 2.5, 0, 0);
        ram.trust(player);
        ram.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(SomniumItems.CLOUD_SADDLE));
        plane.addFreshEntity(ram);
        player.startRiding(ram);
    }

    private static Vec3 at(ClientGameTestContext context) { return context.computeOnClient(mc -> mc.player.getVehicle() == null ? Vec3.ZERO : mc.player.getVehicle().position()); }

    /** Põe os dois de volta no começo da pista, no servidor. */
    private static void rewind(TestSingleplayerContext world, ClientGameTestContext context, double z) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            if (player.getVehicle() == null) throw new AssertionError("caiu do Carneiro");
            player.getVehicle().teleportTo(player.level(), RUNWAY.getX() + 0.5, RUNWAY.getY() + 1, RUNWAY.getZ() + z, Set.of(), 0, 0, false);
        });
        context.waitTicks(SETTLE);
    }

    private static void ride(ClientGameTestContext context, TestSingleplayerContext world) {
        var input = context.getInput();
        context.runOnClient(mc -> mc.player.setYRot(0));
        rewind(world, context, 3);
        input.holdKey(options -> options.keyUp);
        context.waitTicks(20);
        context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        context.takeScreenshot("carneiro_galope");
        Vec3 from = at(context);
        context.waitTicks(40);
        double speed = at(context).subtract(from).horizontalDistance() / 2;
        input.releaseKey(options -> options.keyUp);
        rewind(world, context, 10);
        double high = 0, floor = at(context).y;
        input.holdKeyFor(options -> options.keyJump, 12);
        for (int i = 0; i < 30; i++) {
            context.waitTick();
            high = Math.max(high, at(context).y - floor);
        }
        int across = 0;
        double worst = 99;
        var trace = new StringBuilder();
        for (int i = 0; i < TRIES; i++) {
            rewind(world, context, LENGTH - 16);
            input.holdKey(options -> options.keyUp);
            while (at(context).z < RUNWAY.getZ() + LENGTH - 5.5) context.waitTick();
            input.holdKey(options -> options.keyJump);
            context.waitTicks(11);
            while (at(context).z < RUNWAY.getZ() + LENGTH - 0.6) context.waitTick();
            input.releaseKey(options -> options.keyJump);
            context.waitTicks(3);
            input.holdKey(options -> options.keyJump);
            int ticks = 0;
            while (at(context).z < RUNWAY.getZ() + LENGTH + GAP + 1 && ticks++ < 100) {
                context.waitTick();
                if (i == 0) trace.append(context.<String, RuntimeException>computeOnClient(mc -> String.format("%.2f/%.2f%s ", mc.player.getVehicle().getZ() - RUNWAY.getZ() - LENGTH, mc.player.getVehicle().getY() - RUNWAY.getY() - 1, mc.player.isJumping() ? "p" : "")));
                if (i == 0 && ticks == 14) context.takeScreenshot("carneiro_planando");
            }
            input.releaseKey(options -> options.keyJump);
            input.releaseKey(options -> options.keyUp);
            double y = at(context).y - floor;
            worst = Math.min(worst, y);
            if (y > -0.1) across++;
            context.waitTicks(5);
        }
        System.out.println(String.format("MEDE carneiro: %.2f blocos/s, pulo %.2f, vãos %d de %d, pior altura na chegada %.2f", speed, high, across, TRIES, worst));
        System.out.println("MEDE trajeto: " + trace);
        rewind(world, context, 5);
        if (speed < 6.5 || speed > 7.6 || high < 2.1 || high > 2.6 || across < TRIES) throw new AssertionError("fora do combinado");
    }
}
