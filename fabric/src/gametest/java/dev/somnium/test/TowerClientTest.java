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

/** A Torre da Alvorada num mundo gerado pelo jogo, e o Despertador em ação: as fotos. */
public class TowerClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private ManorIslandPiece tower;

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
                var kind = StructureSite.structure(plane, "dawn_tower");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), new BlockPos(0, 100, 0), 100, false);
                System.out.println("MEDE busca da Torre: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhuma Torre a até 100 regiões");
                tower = (ManorIslandPiece) plane.getChunk(found.getFirst()).getStartForStructure(kind.value()).getPieces().getFirst();
            });
            shot("longe", 28, 30, 62, 0, 34, 0);
            shot("frente", 8, 6, 34, 0, 26, 0);
            shot("relojoaria", 7, 4, 8, -5, 2, -5);
            shot("cafe", 2, 4, 1, -7, 2, 5);
            shot("jardim", 18, 5, 21, 6, 2, 12);
            shot("ponte", 0, 22, 8, 0, 23, 0);
            shot("maquinas", 5, 43, -4, -4, 43, 7);
            shot("bau", 0, 53, 6, 0, 51, 13);
            shot("dormindo", 4, 53, 8, 0, 52, 0);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 9999, 4, false, false));
            });
            for (int i = 0; i < 2; i++) {
                world.getServer().runOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    boss(server.getLevel(Somnium.INSOMNIA_PLANE)).parts().getFirst().hurtServer(server.getLevel(Somnium.INSOMNIA_PLANE), player.damageSources().playerAttack(player), 1);
                });
                client.waitTicks(20);
            }
            act("em_pe", null, 1);
            act("martelada", Attack.HAMMER, 26);
            act("mola", Attack.SPRING, 34);
            act("ponteiros", Attack.HANDS, 45);
            act("cuco", Attack.CUCKOO, 24);
            act("engrenagens", Attack.GEARS, 32);
            act("badaladas", Attack.HOURS, 36);
            world.getServer().runOnServer(server -> boss(server.getLevel(Somnium.INSOMNIA_PLANE)).startRing());
            act("toque", null, 30);
            client.getInput().pressKey(options -> options.keyToggleGui);
            client.waitTicks(105);
            world.getServer().runOnServer(server -> {
                Waker boss = boss(server.getLevel(Somnium.INSOMNIA_PLANE));
                boss.setHealth(boss.getMaxHealth() * 0.3F);
                boss.startRing();
            });
            act("tela", null, 85);
            if (!client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(dev.somnium.client.BossMusic.WAKER))) throw new AssertionError("a luta não tem a música dela");
            client.waitTicks(40);
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var player = server.getPlayerList().getPlayers().getFirst();
                Waker boss = boss(plane);
                boss.setHealth(1);
                boss.setInvulnerableTime(0);
                boss.parts().getLast().hurtServer(plane, player.damageSources().playerAttack(player), 7);
                var blocks = new net.minecraft.world.level.block.state.BlockState[] {SomniumBlocks.ALARM_CLOCK.defaultBlockState(), SomniumBlocks.WAKER_PLUSH.defaultBlockState(), SomniumBlocks.CLOCK_FACE.defaultBlockState()};
                for (int i = 0; i < 3; i++) plane.setBlockAndUpdate(at(-3 + i, 51, 11), blocks[i].setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, tower.door().rotate(net.minecraft.core.Direction.NORTH)));
                look(player, Vec3.atBottomCenterOf(at(-1, 51, 7)), Vec3.atCenterOf(at(-1, 51, 12)));
            });
            client.waitTicks(20);
            client.takeScreenshot("torre_premio");
            client.getInput().pressKey(options -> options.keyToggleGui);
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    private Waker boss(ServerLevel plane) { return ((DawnHubBlockEntity) plane.getBlockEntity(at(0, 50, 0))).boss(); }

    private BlockPos at(int x, int y, int z) { return tower.center().offset(new BlockPos(x, y, z).rotate(tower.door())); }

    /** O jogador fica na beira, e o chefe começa do meio, de frente para ele. */
    private void act(String name, Attack attack, int ticks) {
        world.getServer().runOnServer(server -> {
            Waker boss = boss(server.getLevel(Somnium.INSOMNIA_PLANE));
            if (attack != null) {
                boss.setPos(boss.center());
                boss.begin(attack);
            }
            look(server.getPlayerList().getPlayers().getFirst(), new Vec3(0, 0, 0).add(Vec3.atBottomCenterOf(at(2, 51, 8))), boss.position().add(0, 1.8, 0));
        });
        client.waitTicks(ticks);
        client.takeScreenshot("torre_" + name);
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
        client.takeScreenshot("torre_" + name);
    }
}
