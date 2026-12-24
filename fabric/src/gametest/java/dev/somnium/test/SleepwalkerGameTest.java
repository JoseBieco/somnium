package dev.somnium.test;

import java.util.function.Consumer;

import dev.somnium.entity.Sleepwalker;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.item.OreGear;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SleepwalkerGameTest {
    /** O que o cliente de quem anda contaria ao servidor. */
    static void walk(ServerPlayer player) { player.setKnownMovement(new Vec3(0.2, 0, 0)); }

    static void sprint(ServerPlayer player) {
        player.setSprinting(true);
        walk(player);
    }

    private static void sneak(ServerPlayer player) {
        player.setShiftKeyDown(true);
        walk(player);
    }

    /** O jogador faz {@code act} a cada tick, à distância pedida de um Sonâmbulo que não sai do lugar. Vê se ele acorda em {@code ticks}. */
    private static void hears(GameTestHelper helper, int slot, double distance, int ticks, Consumer<ServerPlayer> act, boolean wakes) {
        var arena = NightmareArena.open(helper, slot);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        boolean[] woke = {false};
        helper.onEachTick(() -> {
            if (++tick[0] < 10) return;
            if (player[0] == null) {
                helper.assertFalse(mob.isAwake(), "acordou sozinho");
                player[0] = arena.player(helper, 0, 0);
            }
            player[0].setPos(mob.position().add(distance, 0, 0));
            act.accept(player[0]);
            woke[0] |= mob.isAwake();
            if (tick[0] < 10 + ticks) return;
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(woke[0] == wakes, (wakes ? "não acordou a " : "acordou a ") + distance);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100) public void andarAcorda(GameTestHelper helper) { hears(helper, 210, 6, 40, SleepwalkerGameTest::walk, true); }
    @GameTest(maxTicks = 100) public void andarLongeNao(GameTestHelper helper) { hears(helper, 211, 7, 40, SleepwalkerGameTest::walk, false); }
    @GameTest(maxTicks = 100) public void correrAcorda(GameTestHelper helper) { hears(helper, 212, 12, 40, SleepwalkerGameTest::sprint, true); }
    @GameTest(maxTicks = 100) public void correrLongeNao(GameTestHelper helper) { hears(helper, 213, 13, 40, SleepwalkerGameTest::sprint, false); }
    @GameTest(maxTicks = 150) public void agachadoNao(GameTestHelper helper) { hears(helper, 214, 1, 100, SleepwalkerGameTest::sneak, false); }
    @GameTest(maxTicks = 150) public void paradoNao(GameTestHelper helper) { hears(helper, 215, 2, 60, player -> player.setKnownMovement(Vec3.ZERO), false); }
    @GameTest(maxTicks = 100) public void espectadorNao(GameTestHelper helper) {
        hears(helper, 216, 3, 40, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            sprint(player);
        }, false);
    }

    private static void block(ServerPlayer player, Holder<GameEvent> event) {
        player.setShiftKeyDown(true);
        player.setKnownMovement(Vec3.ZERO);
        player.level().gameEvent(player, event, player.blockPosition());
    }

    @GameTest(maxTicks = 100) public void colocarAgachadoAcorda(GameTestHelper helper) { hears(helper, 217, 10, 40, player -> block(player, GameEvent.BLOCK_PLACE), true); }
    @GameTest(maxTicks = 100) public void quebrarAgachadoAcorda(GameTestHelper helper) { hears(helper, 218, 10, 40, player -> block(player, GameEvent.BLOCK_DESTROY), true); }
    @GameTest(maxTicks = 100) public void quebrarLongeNao(GameTestHelper helper) { hears(helper, 219, 14, 40, player -> block(player, GameEvent.BLOCK_DESTROY), false); }

    /** Quebra de verdade, pelo caminho do jogo. */
    @GameTest(maxTicks = 100) public void quebraDeVerdade(GameTestHelper helper) {
        hears(helper, 220, 10, 40, player -> {
            BlockPos pos = player.blockPosition().east();
            player.setKnownMovement(Vec3.ZERO);
            player.level().setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
            player.gameMode.destroyBlock(pos);
        }, true);
    }

    /** Vai ao lugar do barulho. Quem saiu dali, parado e agachado, escapa; e, sem ouvir mais nada, ele volta a dormir. */
    @GameTest(maxTicks = 320)
    public void vaiAoBarulhoEVoltaADormir(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 221);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        ServerPlayer[] player = {null};
        Vec3 noise = arena.at(8, 1, 0);
        double[] closest = {99};
        int[] tick = {0}, slept = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 10) {
                player[0] = arena.player(helper, 8, 6);
                player[0].setShiftKeyDown(true);
                mob.hear(noise);
            }
            if (tick[0] < 10) return;
            closest[0] = Math.min(closest[0], mob.position().distanceTo(noise));
            if (slept[0] == 0 && !mob.isAwake()) slept[0] = tick[0] - 10;
            if (tick[0] < 230) return;
            float health = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(closest[0] < 2, "só chegou a " + closest[0] + " do barulho");
            helper.assertTrue(health == 20, "atacou quem saiu do lugar, vida " + health);
            helper.assertTrue(slept[0] >= 199 && slept[0] <= 202, "dormiu depois de " + slept[0]);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void atacaQuemFicou(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 222);
        Sleepwalker mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) {
                player[0] = arena.player(helper, 6, 0);
                mob.hear(player[0].position());
            }
            if (tick[0] < 10 || player[0].getHealth() == 20 && tick[0] < 120) return;
            float health = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health == 15, "vida " + health);
            helper.succeed();
        });
    }

    @GameTest
    public void atributos(GameTestHelper helper) {
        var mob = SomniumEntities.SLEEPWALKER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        helper.assertTrue(mob.getMaxHealth() == 26 && mob.getAttributeValue(Attributes.ATTACK_DAMAGE) == 5 && mob.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.32, "atributos");
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 223, SomniumEntities.SLEEPWALKER, OreGear.LUNARITE.raw, 100, (min, max) -> min == 0 && max >= 1 && max <= 4);
    }

    /** 5% de 600 dá 30; fora de 10 a 60 a chance seria outra. */
    @GameTest(maxTicks = 60)
    public void livro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 224);
        helper.runAfterDelay(10, () -> {
            var player = arena.player(helper, 5, 0);
            int books = 0;
            for (int i = 0; i < 600; i++) {
                var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
                mob.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1000);
                mob.discard();
                for (ItemEntity drop : arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(6))) {
                    if (drop.getItem().is(Items.ENCHANTED_BOOK)) books++;
                    drop.discard();
                }
            }
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(books >= 10 && books <= 60, books + " livros");
            helper.succeed();
        });
    }
}
