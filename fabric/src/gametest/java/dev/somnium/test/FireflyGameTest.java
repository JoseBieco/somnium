package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public class FireflyGameTest {
    private static ServerLevel plane(GameTestHelper helper) { return helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE); }

    private static MemoryFirefly swarm(ServerLevel level, Vec3 at) {
        MemoryFirefly firefly = SomniumEntities.MEMORY_FIREFLY.create(level, EntitySpawnReason.COMMAND);
        firefly.snapTo(at);
        level.addFreshEntity(firefly);
        return firefly;
    }

    private static void force(ServerLevel plane, Vec3 at, boolean forced) {
        BlockPos pos = BlockPos.containing(at);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) plane.setChunkForced((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z, forced);
    }

    /** Põe um jogador parado no ar do Plano, com um Relógio na mão dada, e um bando ao lado. Observa por 200 ticks. */
    private static void watch(GameTestHelper helper, Vec3 at, InteractionHand hand, java.util.function.BiConsumer<ServerPlayer, List<Vec3>> check) {
        ServerLevel plane = plane(helper);
        force(plane, at, true);
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
        player.setItemInHand(hand, new ItemStack(Items.CLOCK));
        player.teleportTo(plane, at.x, at.y, at.z, java.util.Set.of(), 0, 0, true);
        List<Vec3> path = new ArrayList<>();
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(plane.isPositionEntityTicking(BlockPos.containing(at)), "o chunk não carregou")).thenExecute(() -> {
            MemoryFirefly firefly = swarm(plane, at.add(0, 1, 2));
            for (int i = 0; i <= 200; i++) helper.runAfterDelay(i + 1, () -> path.add(firefly.position()));
            helper.runAfterDelay(202, () -> {
                firefly.discard();
                force(plane, at, false);
                TestPlayers.leave(player);
                check.accept(player, path);
                helper.succeed();
            });
        });
    }

    @GameTest(maxTicks = 600)
    public void guiaEEspera(GameTestHelper helper) {
        watch(helper, new Vec3(300.5, 230, 0.5), InteractionHand.OFF_HAND, (player, path) -> {
            double closer = path.getFirst().horizontalDistance() - path.getLast().horizontalDistance();
            helper.assertTrue(closer >= 5, "aproximou " + closer);
            helper.assertTrue(JournalGameTest.state(player, "memory_firefly") == dev.somnium.journal.Journal.State.STUDIED, "segui-lo não o estudou");
            for (Vec3 at : path) helper.assertTrue(at.distanceTo(new Vec3(300.5, 230, 0.5)) <= 12, "deixou o jogador para trás: " + at);
        });
    }

    @GameTest(maxTicks = 600)
    public void maoPrincipal(GameTestHelper helper) {
        watch(helper, new Vec3(0.5, 230, 300.5), InteractionHand.MAIN_HAND, (player, path) -> {
            double closer = path.getFirst().horizontalDistance() - path.getLast().horizontalDistance();
            helper.assertTrue(Math.abs(closer) < 7 && path.stream().allMatch(at -> at.distanceTo(path.getFirst()) < 8), "guiou com o Relógio na mão principal: " + closer);
            helper.assertTrue(JournalGameTest.state(player, "memory_firefly") != dev.somnium.journal.Journal.State.STUDIED, "estudou sem seguir");
        });
    }

    /** Já perto do portal e sem estruturas na tag: fica por ali. */
    @GameTest(maxTicks = 600)
    public void pertoDoPortal(GameTestHelper helper) {
        watch(helper, new Vec3(40.5, 230, 40.5), InteractionHand.OFF_HAND, (player, path) ->
            helper.assertTrue(path.stream().allMatch(at -> at.distanceTo(path.getFirst()) < 8), "guiou sem destino"));
    }

    @GameTest
    public void intocavel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MemoryFirefly firefly = helper.spawnWithNoFreeWill(SomniumEntities.MEMORY_FIREFLY, new BlockPos(3, 3, 3));
        firefly.setNoAi(true); // sem isto ele passeia sozinho
        Vec3 before = firefly.position();
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        player.attack(firefly);
        boolean hurt = firefly.hurtServer(level, level.damageSources().playerAttack(player), 100);
        firefly.push(player);
        TestPlayers.leave(player);
        level.explode(null, before.x + 1, before.y, before.z, 2, Level.ExplosionInteraction.NONE);
        helper.assertFalse(hurt || !firefly.isAlive(), "sofreu dano");
        helper.assertTrue(firefly.getPistonPushReaction() == PushReaction.IGNORE_ENTITY && !firefly.isPushable() && !firefly.isPickable(), "pode ser empurrado ou atacado");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(firefly.position().equals(before), "saiu do lugar: " + firefly.position());
            firefly.kill(level);
            helper.assertFalse(firefly.isAlive(), "o comando kill não removeu");
            helper.succeed();
        });
    }

    /** Mede o tick dos bandos direto, para os outros testes não entrarem na conta. */
    @GameTest
    public void custo(GameTestHelper helper) {
        List<MemoryFirefly> swarms = new ArrayList<>();
        for (int i = 0; i < 40; i++) swarms.add(helper.spawn(SomniumEntities.MEMORY_FIREFLY, new BlockPos(1 + i % 6, 3, 1 + i / 7)));
        for (int i = 0; i < 100; i++) swarms.forEach(MemoryFirefly::tick);
        long start = System.nanoTime();
        for (int i = 0; i < 200; i++) swarms.forEach(MemoryFirefly::tick);
        double millis = (System.nanoTime() - start) / 200.0 / 1_000_000;
        swarms.forEach(MemoryFirefly::discard);
        Somnium.LOG.info("40 bandos: {} ms por tick", millis);
        helper.assertTrue(millis < 1, "40 bandos custam " + millis + " ms por tick");
        helper.succeed();
    }
}
