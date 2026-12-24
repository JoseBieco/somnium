package dev.somnium.test;

import java.util.List;
import java.util.function.BiConsumer;

import dev.somnium.Somnium;
import dev.somnium.entity.BarkEye;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

public class BarkEyeGameTest {
    /** Tronco no meio da arena, com o Olho no bloco 2, virado para +x. */
    private static BarkEye eye(NightmareArena arena) {
        for (int y = 1; y <= 5; y++) arena.level().setBlock(arena.floor().above(y), SomniumBlocks.PARALYSIS_LOG.defaultBlockState(), 2);
        BarkEye eye = arena.spawn(SomniumEntities.BARK_EYE, 0, 2, 0);
        eye.attach(arena.floor().above(2), Direction.EAST);
        return eye;
    }

    private interface Check { void run(BarkEye eye, ServerPlayer player, int tick); }

    /** Um jogador em ({@code x}, {@code z}) a partir do tick 10; confere a cada tick até {@code ticks} depois disso. */
    private static void watch(GameTestHelper helper, int slot, double x, double z, int ticks, BiConsumer<NightmareArena, ServerPlayer> setup, Check each, Check end) {
        var arena = NightmareArena.open(helper, slot);
        var eye = eye(arena);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] < 10) return;
            if (player[0] == null) {
                player[0] = arena.player(helper, x, z);
                setup.accept(arena, player[0]);
            }
            each.run(eye, player[0], tick[0] - 10);
            if (tick[0] < 10 + ticks) return;
            try {
                end.run(eye, player[0], ticks);
            } finally {
                TestPlayers.leave(player[0]);
                arena.close();
            }
            helper.succeed();
        });
    }

    private static void opens(GameTestHelper helper, int slot, double x, double z, int ticks, BiConsumer<NightmareArena, ServerPlayer> setup, boolean opens) {
        boolean[] opened = {false};
        watch(helper, slot, x, z, ticks, setup, (eye, player, tick) -> opened[0] |= eye.isOpen(), (eye, player, tick) -> helper.assertTrue(opened[0] == opens, opens ? "não abriu" : "abriu"));
    }

    // O Olho fica 0,9 à frente do meio do tronco.
    @GameTest(maxTicks = 80) public void abre(GameTestHelper helper) { opens(helper, 250, 16.8, 0, 30, (arena, player) -> {}, true); }
    @GameTest(maxTicks = 80) public void longeNao(GameTestHelper helper) { opens(helper, 251, 17.9, 0, 30, (arena, player) -> {}, false); }
    @GameTest(maxTicks = 80) public void atrasNao(GameTestHelper helper) { opens(helper, 252, -5, 3, 30, (arena, player) -> {}, false); }

    @GameTest(maxTicks = 150)
    public void nevoaTapa(GameTestHelper helper) {
        opens(helper, 253, 8, 0, 100, (arena, player) -> {
            for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(4, 1, -3), arena.floor().offset(4, 5, 3))) arena.level().setBlock(pos, SomniumBlocks.SOLID_MIST.defaultBlockState(), 2);
        }, false);
    }

    @GameTest(maxTicks = 150)
    public void emTregua(GameTestHelper helper) {
        opens(helper, 254, 5, 0, 100, (arena, player) -> player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(OreGear.UMBRITE.leggings)), false);
    }

    /** Primeira lágrima 20 ticks depois de abrir, as outras a cada 50; cada uma tira 4. */
    @GameTest(maxTicks = 250)
    public void ritmo(GameTestHelper helper) {
        var shots = new java.util.ArrayList<Integer>();
        var seen = new java.util.HashSet<Integer>();
        int[] opened = {-1};
        float[] lost = {0};
        watch(helper, 255, 8, 0, 160, (arena, player) -> {}, (eye, player, tick) -> {
            if (opened[0] < 0 && eye.isOpen()) opened[0] = tick;
            for (var tear : eye.level().getEntitiesOfClass(dev.somnium.entity.EyeTear.class, eye.getBoundingBox().inflate(16))) if (seen.add(tear.getId())) shots.add(tick - opened[0]);
            if (lost[0] == 0) lost[0] = 20 - player.getHealth();
        }, (eye, player, tick) -> {
            helper.assertTrue(shots.size() == 3, "tiros em " + shots);
            for (int i = 0; i < 3; i++) helper.assertTrue(Math.abs(shots.get(i) - (20 + 50 * i)) <= 2, "tiros em " + shots);
            helper.assertTrue(lost[0] == 4, "tirou " + lost[0]);
        });
    }

    /** Chama Rastejante e Vex a até 16 blocos dele, e não a Sentinela. */
    @GameTest(maxTicks = 100)
    public void avisa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 256);
        var eye = eye(arena);
        var near = List.of(arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0.9, 1, 15), arena.spawn(SomniumEntities.DISTORTED_VEX, 0.9, 1, -15));
        var far = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0.9, 1, 17.5);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, -10, 1, 0);
        for (var mob : List.of(near.get(0), near.get(1), far, sentinel)) mob.setNoAi(true);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) player[0] = arena.player(helper, 14, 0);
            if (tick[0] < 50) return;
            boolean called = near.stream().allMatch(mob -> mob.getTarget() == player[0]), others = far.getTarget() != null || sentinel.getTarget() != null;
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(eye.isOpen() && called, "não chamou o Rastejante e o Vex");
            helper.assertFalse(others, "chamou quem estava longe, ou a Sentinela");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 80)
    public void troncoQuebrado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 257);
        var eye = eye(arena);
        helper.startSequence().thenIdle(15).thenExecute(() -> helper.assertTrue(eye.isAlive(), "sumiu com o tronco inteiro"))
            .thenExecute(() -> arena.level().destroyBlock(arena.floor().above(2), false)).thenIdle(20).thenExecute(() -> {
                int drops = arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(10)).size();
                boolean gone = eye.isRemoved();
                arena.close();
                helper.assertTrue(gone, "continua sem tronco");
                helper.assertTrue(drops == 0, "deixou " + drops);
            }).thenSucceed();
    }

    @GameTest(maxTicks = 60)
    public void naoSeMove(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 258);
        var eye = eye(arena);
        var before = eye.position();
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            eye.push(2, 1, 2);
            eye.setHealth(18);
            arena.level().explode(null, eye.getX() + 2, eye.getY(), eye.getZ(), 1, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        }).thenIdle(20).thenExecute(() -> {
            double moved = eye.position().distanceTo(before);
            float turned = eye.getYRot();
            arena.close();
            helper.assertTrue(moved == 0 && turned == Direction.EAST.toYRot(), "andou " + moved + ", virou para " + turned);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 80)
    public void recarrega(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 259);
        var eye = eye(arena);
        BarkEye[] loaded = {null};
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            var level = arena.level();
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            eye.saveWithoutId(out);
            eye.discard();
            loaded[0] = SomniumEntities.BARK_EYE.create(level, EntitySpawnReason.LOAD);
            loaded[0].load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            loaded[0].setUUID(java.util.UUID.randomUUID());
            level.addFreshEntity(loaded[0]);
        }).thenIdle(20).thenExecute(() -> {
            helper.assertTrue(loaded[0].isAlive() && loaded[0].position().equals(eye.position()) && loaded[0].getYRot() == Direction.EAST.toYRot(), "não voltou ao tronco");
            arena.level().destroyBlock(arena.floor().above(2), false);
        }).thenIdle(20).thenExecute(() -> {
            boolean gone = loaded[0].isRemoved();
            arena.close();
            helper.assertTrue(gone, "não percebeu que o tronco sumiu");
        }).thenSucceed();
    }

    @GameTest
    public void atributos(GameTestHelper helper) {
        var eye = SomniumEntities.BARK_EYE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(eye.getMaxHealth() == 18 && eye.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4, "atributos");
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 260, SomniumEntities.BARK_EYE, OreGear.UMBRITE.raw, 100, (min, max) -> min == 0 && max >= 2 && max <= 5);
    }

    /** Uma em cada dez árvores, sempre no tronco, de 2 a 5 blocos do chão e com ar à frente. */
    @GameTest(maxTicks = 200)
    public void dezPorCento(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 261);
        var level = arena.level();
        helper.runAfterDelay(10, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-3, 0, -3), arena.floor().offset(3, 0, 3))) level.setBlock(pos, SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
            var tree = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(Somnium.id("paralysis_tree"));
            int eyes = 0;
            var rules = level.getGameRules();
            for (int seed = -100; seed < 1000; seed++) {
                rules.set(net.minecraft.world.level.gamerules.GameRules.SPAWN_MONSTERS, seed >= 0, level.getServer());
                for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-9, 1, -9), arena.floor().offset(9, 16, 9))) if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
                helper.assertTrue(tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed * 7919L), arena.floor().above()), "a árvore não nasceu");
                var found = level.getEntitiesOfClass(BarkEye.class, new AABB(arena.floor()).inflate(12));
                helper.assertTrue(seed >= 0 || found.isEmpty(), "nasceu com spawn_monsters desligado");
                helper.assertTrue(found.size() <= 1, found.size() + " na mesma árvore");
                for (BarkEye eye : found) {
                    eyes++;
                    BlockPos at = eye.blockPosition();
                    int height = at.getY() - arena.floor().getY() - 1;
                    helper.assertTrue(level.getBlockState(at).isAir() && level.getBlockState(at.relative(Direction.fromYRot(eye.getYRot()).getOpposite())).is(SomniumBlocks.PARALYSIS_LOG), "fora do tronco");
                    helper.assertTrue(height >= 2 && height <= 5 && eye.isPersistenceRequired(), "a " + height + " do chão");
                    eye.discard();
                }
            }
            arena.close();
            helper.assertTrue(eyes >= 80 && eyes <= 120, eyes + " em 1000 árvores");
            helper.succeed();
        });
    }
}
