package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class CrawlingPhantomGameTest {
    /** Um jogador parado à distância pedida. Devolve se o Phantom atacou em 40 ticks. */
    private static void approach(GameTestHelper helper, int slot, double distance, boolean crouching, boolean attacks) {
        var arena = NightmareArena.open(helper, slot);
        var phantom = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0, 1, 0);
        // Sem passear: a margem é de 10 cm. O bote não usa esta velocidade.
        phantom.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 20) {
                player[0] = arena.player(helper, 0, 0);
                player[0].setShiftKeyDown(crouching);
                Vec3 pos = phantom.position().add(distance, 0, 0);
                player[0].setPos(pos);
            }
            if (tick[0] < 60) return;
            boolean hurt = player[0].getHealth() < 20;
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(hurt == attacks, (attacks ? "não atacou a " : "atacou a ") + distance + (crouching ? " agachado" : " em pé"));
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100) public void distanciaEmPeLonge(GameTestHelper helper) { approach(helper, 11, 4.1, false, false); }
    @GameTest(maxTicks = 100) public void distanciaEmPePerto(GameTestHelper helper) { approach(helper, 12, 3.9, false, true); }
    @GameTest(maxTicks = 100) public void distanciaAgachadoLonge(GameTestHelper helper) { approach(helper, 13, 1.6, true, false); }
    @GameTest(maxTicks = 100) public void distanciaAgachadoPerto(GameTestHelper helper) { approach(helper, 14, 1.4, true, true); }

    @GameTest(maxTicks = 300)
    public void bote(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 15);
        CrawlingPhantom phantom = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0, 1, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0}, hit = {0};
        float[] health = {0};
        List<Integer> hidden = new ArrayList<>();
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 20) {
                helper.assertTrue(phantom.isCamouflaged(), "parado e visível");
                player[0] = arena.player(helper, 0, 0);
                player[0].setPos(phantom.position().add(3, 0, 0));
            }
            if (hit[0] == 0 && player[0] != null && player[0].getHealth() < 20) {
                hit[0] = tick[0];
                health[0] = player[0].getHealth();
                TestPlayers.leave(player[0]);
            }
            if (hit[0] > 0 && phantom.isCamouflaged()) hidden.add(tick[0] - hit[0]);
            if (tick[0] < 280) return;
            arena.close();
            helper.assertTrue(hit[0] > 0 && health[0] == 13, "acerto no tick " + hit[0] + ", vida " + health[0]);
            helper.assertTrue(!hidden.isEmpty() && hidden.getFirst() >= 60, "camuflado de novo depois de " + hidden.stream().findFirst());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 500)
    public void lavanda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 16);
        BlockPos flower = arena.floor().offset(0, 1, 0);
        arena.level().setBlock(flower.below(), SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
        arena.level().setBlock(flower, SomniumBlocks.SPECTRAL_LAVENDER.defaultBlockState(), 2);
        var phantom = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 9.5, 1, 0);
        var player = arena.player(helper, 6.5, 0);
        phantom.setTarget(player);
        double[] closest = {99};
        int[] tick = {0};
        helper.onEachTick(() -> {
            closest[0] = Math.min(closest[0], phantom.position().distanceTo(Vec3.atCenterOf(flower)));
            if (++tick[0] < 400) return;
            float health = player.getHealth();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(closest[0] >= 8 && health == 20, "chegou a " + closest[0] + ", vida do jogador " + health);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 40)
    public void sinos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 17);
        var near = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0, 1, 0);
        // O chunk leva um instante para mostrar o mob às buscas.
        helper.runAfterDelay(10, () -> {
            for (var source : BellEffects.Source.values()) for (int distance : new int[] {16, 17}) {
                near.removeAllEffects();
                BellEffects.ring(arena.level(), near.position().add(distance, 0, 0), source);
                var glow = near.getEffect(MobEffects.GLOWING);
                boolean expected = distance == 16 && source != BellEffects.Source.NOTE_BLOCK;
                helper.assertTrue(expected ? glow != null && glow.getDuration() == 200 : glow == null, source + " a " + distance + ": " + glow);
            }
            arena.close();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 18, SomniumEntities.CRAWLING_PHANTOM, Items.PHANTOM_MEMBRANE, 100, (min, max) -> min == 0 && max >= 1 && max <= 4);
    }

    /** Apanhar sem parar o deixa à vista, mas não o impede de atacar. */
    @GameTest(maxTicks = 160)
    public void revidaApanhando(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 59);
        var phantom = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0, 1, 0);
        // Sem recuo: aqui só importa se ele ataca, não se o golpe o afasta.
        phantom.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 20) player[0] = arena.player(helper, 3, 0);
            if (tick[0] >= 20 && tick[0] % 20 == 0) phantom.hurtServer(arena.level(), player[0].damageSources().playerAttack(player[0]), 1);
            if (tick[0] < 130) return;
            float health = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health < 20, "não atacou enquanto apanhava");
            helper.succeed();
        });
    }
}
