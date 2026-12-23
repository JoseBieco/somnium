package dev.somnium.test;

import dev.somnium.entity.GazeRules;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A Sentinela nasce em x = 0. Os jogadores ficam em x positivo: {@link #LOOK} olha para ela, {@link #AWAY} dá as costas. */
public class SentinelGameTest {
    private static final float LOOK = 90, AWAY = -90;

    private static ServerPlayer player(NightmareArena arena, GameTestHelper helper, double x, double z, float yaw) {
        var player = arena.player(helper, x, z);
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        return player;
    }

    private static void turn(ServerPlayer player, float yaw) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
    }

    @GameTest(maxTicks = 100)
    public void umOlhando(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 31);
        var watcher = player(arena, helper, 10, 0, LOOK);
        var other = player(arena, helper, 6, 0, AWAY);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        Vec3[] start = {null};
        helper.startSequence().thenIdle(20).thenExecute(() -> start[0] = sentinel.position()).thenIdle(40).thenExecute(() -> {
            double moved = sentinel.position().distanceTo(start[0]);
            TestPlayers.leave(watcher);
            TestPlayers.leave(other);
            arena.close();
            helper.assertTrue(moved < 0.01, "andou " + moved);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 200)
    public void ninguem(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 32);
        var player = player(arena, helper, 10, 0, AWAY);
        arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (player.getHealth() == 20) return;
            float health = player.getHealth();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(health == 10, "vida " + health + " no tick " + tick[0]);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void folga(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 33);
        var player = player(arena, helper, 10, 0, LOOK);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        int[] tick = {-20};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) turn(player, AWAY);
            helper.assertTrue(sentinel.isFrozen() == now < 4, now + " ticks depois do olhar: congelada " + sentinel.isFrozen());
            if (now < 6) return;
            TestPlayers.leave(player);
            arena.close();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void obstaculos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 34);
        var player = player(arena, helper, 10, 0, LOOK);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        sentinel.setNoAi(true);
        var sequence = helper.startSequence();
        record Wall(BlockState block, int height, boolean frozen) {}
        for (var wall : new Wall[] {new Wall(SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 5, false), new Wall(SomniumBlocks.SOLID_MIST.defaultBlockState(), 5, true),
            new Wall(Blocks.GLASS.defaultBlockState(), 5, true), new Wall(SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 1, true)}) {
            sequence.thenExecute(() -> {
                for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(5, 1, -8), arena.floor().offset(5, 5, 8)))
                    arena.level().setBlock(pos, pos.getY() <= arena.floor().getY() + wall.height ? wall.block : Blocks.AIR.defaultBlockState(), 2);
            }).thenIdle(12).thenExecute(() -> helper.assertTrue(sentinel.isFrozen() == wall.frozen, wall + ": congelada " + sentinel.isFrozen()));
        }
        sequence.thenExecute(() -> {
            TestPlayers.leave(player);
            arena.close();
        }).thenSucceed();
    }

    @GameTest(maxTicks = 100)
    public void espectador(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 35);
        var player = player(arena, helper, 10, 0, LOOK);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        sentinel.setNoAi(true);
        var sequence = helper.startSequence();
        for (GameType mode : GameType.values()) sequence.thenExecute(() -> player.setGameMode(mode)).thenIdle(12).thenExecute(() ->
            helper.assertTrue(sentinel.isFrozen() == mode.isSurvival(), mode + ": congelada " + sentinel.isFrozen()));
        sequence.thenExecute(() -> {
            TestPlayers.leave(player);
            arena.close();
        }).thenSucceed();
    }

    @GameTest(maxTicks = 60)
    public void reducao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 36);
        var player = player(arena, helper, 10, 0, LOOK);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            sentinel.hurtServer(arena.level(), player.damageSources().playerAttack(player), 10);
            float health = sentinel.getHealth();
            boolean killable = sentinel.hurtServer(arena.level(), player.damageSources().genericKill(), Float.MAX_VALUE) && sentinel.isDeadOrDying();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(health == 37.5F, "vida " + health);
            helper.assertTrue(killable, "/kill não mata");
        }).thenSucceed();
    }

    @GameTest(maxTicks = 200)
    public void recuperacao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 37);
        var player = player(arena, helper, 4, 0, AWAY);
        ParalysisSentinel sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        int[] since = {-1};
        Vec3[] spot = {null};
        helper.onEachTick(() -> {
            if (since[0] < 0) {
                if (player.getHealth() == 20) return;
                since[0] = 0;
                spot[0] = sentinel.position();
            }
            int now = since[0]++;
            if (now == 5) {
                turn(player, LOOK);
                player.setPos(arena.at(8, 1, 0));
            }
            if (now == 10) {
                sentinel.hurtServer(arena.level(), player.damageSources().generic(), 10);
                helper.assertTrue(sentinel.isRecovering() && sentinel.getHealth() == 30, "logo depois do ataque: vida " + sentinel.getHealth());
            }
            if (now == 28) helper.assertTrue(sentinel.isRecovering() && sentinel.position().distanceTo(spot[0]) < 0.2, "andou " + sentinel.position().distanceTo(spot[0]));
            if (now < 40) return;
            sentinel.hurtServer(arena.level(), player.damageSources().generic(), 10);
            float health = sentinel.getHealth();
            boolean recovering = sentinel.isRecovering();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(!recovering && health == 27.5F, "depois da recuperação: vida " + health);
            helper.succeed();
        });
    }

    /** A pose de corrida só vale enquanto ela sai do lugar: não vista de frente, nem parada depois do golpe. */
    @GameTest(maxTicks = 200)
    public void soCorreAndando(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 201);
        var player = player(arena, helper, 14, 0, AWAY);
        ParalysisSentinel sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        int[] ran = {0}, seen = {0}, still = {0};
        Vec3[] last = {sentinel.position()};
        helper.onEachTick(() -> {
            boolean moved = sentinel.position().distanceTo(last[0]) > 0.02;
            last[0] = sentinel.position();
            still[0] = moved ? 0 : still[0] + 1;
            if (moved && sentinel.isRunning()) ran[0]++;
            if (still[0] > 6) helper.assertTrue(!sentinel.isRunning(), "corre sem sair do lugar há " + still[0] + " ticks");
            if (ran[0] == 10 && seen[0] == 0) turn(player, LOOK);
            if (ran[0] >= 10 && seen[0] < 30 && sentinel.isFrozen()) {
                if (++seen[0] > 1) helper.assertTrue(!sentinel.isRunning(), "vista, ficou na pose de corrida");
                if (seen[0] == 30) turn(player, AWAY);
            }
            if (!sentinel.isRecovering() || still[0] < 20) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(seen[0] == 30, "nunca foi vista correndo");
            helper.succeed();
        });
    }

    /** Os galhos da Floresta são finos, mas barram: ela contorna em vez de empurrá-los. */
    @GameTest(maxTicks = 300)
    public void contornaGalhos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 173);
        var player = player(arena, helper, 12, 0, AWAY);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(5, 1, -5), arena.floor().offset(5, 3, 5))) arena.level().setBlock(pos, SomniumBlocks.PARALYSIS_BRANCH.defaultBlockState(), 2);
        // Já com o alvo: notar alguém atrás dos galhos leva de 2 a 40 segundos, e aqui só importa o caminho.
        arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0).setTarget(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getHealth() < 20, "ela não chegou ao jogador");
            TestPlayers.leave(player);
            arena.close();
        });
    }

    /** Quem joga vira as costas por pouco tempo: ela já aproveita a primeira brecha, sem demorar a notar o jogador. */
    @GameTest(maxTicks = 200)
    public void brechaCurta(GameTestHelper helper) {
        for (int i = 0; i < 6; i++) startles(helper, 160 + i, 40, false, i == 5);
    }

    /** Encarada por muito tempo no meio da perseguição, ela não esquece o caminho. */
    @GameTest(maxTicks = 500)
    public void encaradaLonga(GameTestHelper helper) {
        for (int i = 0; i < 6; i++) startles(helper, 166 + i, 300, false, i == 5);
    }

    /** Quem a vê vira a presa, mesmo que ela não o enxergue: a Névoa e os galhos tapam só um dos lados. */
    @GameTest(maxTicks = 200)
    public void vistaAtravesDaNevoa(GameTestHelper helper) { startles(helper, 172, 40, true, true); }

    /** Olha por {@code stare} ticks, dá as costas por 15, e mede quanto ela andou. Numa encarada longa, já vinha perseguindo. */
    private static void startles(GameTestHelper helper, int slot, int stare, boolean mist, boolean last) {
        var arena = NightmareArena.open(helper, slot);
        if (mist) for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(8, 1, -20), arena.floor().offset(8, 6, 20))) arena.level().setBlock(pos, SomniumBlocks.SOLID_MIST.defaultBlockState(), 2);
        var player = player(arena, helper, 18, 0, stare > 100 ? AWAY : LOOK);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, -10, 1, 0);
        int[] tick = {stare > 100 ? -1 : 0}, moved = {0};
        Vec3[] before = {sentinel.position()};
        helper.onEachTick(() -> {
            boolean step = sentinel.position().distanceTo(before[0]) > 0.02;
            before[0] = sentinel.position();
            if (tick[0] < 0) {
                if (sentinel.getX() < arena.at(-4, 1, 0).x) return;
                turn(player, LOOK);
            }
            int now = ++tick[0];
            if (now == stare) turn(player, AWAY);
            if (now > stare && step) moved[0]++;
            if (now != stare + 15) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(moved[0] >= 8, "depois de " + stare + " ticks vista, andou só " + moved[0] + " de 15");
        });
        if (last) helper.runAfterDelay(stare + (stare > 100 ? 160 : 40), helper::succeed);
    }

    @GameTest(maxTicks = 100)
    public void queda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 38);
        var player = player(arena, helper, 10, 0, LOOK);
        player.setXRot(-15);
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 6, 0);
        boolean[] thawed = {false};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] > 5 && !sentinel.isFrozen()) thawed[0] = true;
            if (tick[0] < 50) return;
            double y = sentinel.getY() - arena.at(0, 1, 0).y;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(!thawed[0] && Math.abs(y) < 0.01, "descongelou " + thawed[0] + ", a " + y + " do chão");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 40)
    public void drop(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 39, SomniumEntities.PARALYSIS_SENTINEL, SomniumItems.WAKEFULNESS_ESSENCE, 100, (min, max) -> min == 1 && max >= 2 && max <= 4);
    }

    /** Ponto a {@code degrees} da direção do olhar, girando para o lado. */
    private static boolean seen(Vec3 look, double degrees, double distance) {
        Vec3 eye = new Vec3(100, 70, -40), side = Math.abs(look.y) > 0.9 ? new Vec3(1, 0, 0) : look.cross(new Vec3(0, 1, 0)).normalize();
        double angle = Math.toRadians(degrees);
        return GazeRules.isSeen(eye, look, eye.add(look.scale(Math.cos(angle)).add(side.scale(Math.sin(angle))).scale(distance)));
    }

    @GameTest
    public void cone(GameTestHelper helper) {
        for (Vec3 look : new Vec3[] {new Vec3(0, 0, 1), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(1, 1, 1).normalize()}) {
            helper.assertTrue(seen(look, 34, 10) && !seen(look, 36, 10) && !seen(look, 180, 10), "ângulo, olhando para " + look);
            helper.assertTrue(seen(look, 0, 31.99) && !seen(look, 0, 33), "distância, olhando para " + look);
        }
        helper.succeed();
    }
}
