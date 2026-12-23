package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverClone;
import dev.somnium.client.LucidityOutline;
import dev.somnium.item.WakefulnessItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** O que cada peça de Vigília faz contra os golpes do Tecelão. */
public class WeaverWakefulnessGameTest {
    @GameTest(maxTicks = 200)
    public void elmoMarcaOVerdadeiro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 202);
        var plain = arena.player(helper, 0, 0);
        var helmed = arena.player(helper, 2, 0);
        helmed.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
        var boss = WeaverGameTest.boss(arena, 200, 350);
        List<WeaverClone> clones = new ArrayList<>();
        WeaverGameTest.ticks(helper, now -> {
            for (var player : List.of(plain, helmed)) player.setHealth(20);
            if (now == 4) helper.assertFalse(LucidityOutline.shows(helmed, boss), "marcado sem clones");
            if (now == 5) {
                boss.split();
                clones.addAll(arena.level().getEntitiesOfClass(WeaverClone.class, boss.getBoundingBox().inflate(64)));
                helper.assertTrue(clones.size() == 2, "clones: " + clones.size());
            }
            if (now <= 5) return;
            int age = clones.getFirst().tickCount;
            helper.assertTrue(LucidityOutline.shows(helmed, boss) == age >= 40, "clones há " + age + " ticks: " + LucidityOutline.shows(helmed, boss));
            helper.assertFalse(LucidityOutline.shows(plain, boss) || clones.stream().anyMatch(clone -> LucidityOutline.shows(helmed, clone)), "marcou para quem não usa, ou marcou um clone");
            if (age < 45) return;
            clones.forEach(clone -> clone.discard());
            boolean after = LucidityOutline.shows(helmed, boss);
            TestPlayers.leave(plain);
            TestPlayers.leave(helmed);
            arena.close();
            helper.assertFalse(after, "marcado depois de os clones sumirem");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void calcasNaTeia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 203);
        var players = List.of(arena.player(helper, -8, 0), arena.player(helper, 8, 0));
        players.get(1).setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
        var boss = WeaverGameTest.boss(arena, 200, 350);
        boss.setNoAi(true);
        List<TemporalWeb> webs = new ArrayList<>();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) for (ServerPlayer player : players) webs.add(TemporalWeb.weave(arena.level(), boss, player.position()));
            if (now <= 5 || players.stream().anyMatch(player -> player.getHealth() == 20)) return;
            var got = players.stream().map(player -> player.getHealth() + " " + player.hasEffect(MobEffects.SLOWNESS)).toList();
            players.forEach(TestPlayers::leave);
            boss.discard();
            arena.close();
            helper.assertTrue(got.equals(List.of("15.0 true", "15.0 false")), "sem e com calças: " + got);
            helper.succeed();
        });
    }

    private static float fall(ServerPlayer player) {
        player.removeAllEffects();
        player.setHealth(20);
        player.damageCooldownTime = 0;
        player.causeFallDamage(13, 1, player.damageSources().fall());
        return 20 - player.getHealth();
    }

    @GameTest(maxTicks = 300)
    public void botasNaInversao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 204);
        var bare = arena.player(helper, 0, 0);
        var booted = arena.player(helper, 2, 0);
        var late = arena.player(helper, 4, 0);
        for (var player : List.of(booted, late)) player.setItemSlot(EquipmentSlot.FEET, new ItemStack(WakefulnessItems.BOOTS));
        for (var player : List.of(booted, late)) player.doTick(); // põe os atributos das botas
        var boss = WeaverGameTest.boss(arena, 100, 350);
        List<Float> got = new ArrayList<>();
        int[] lifted = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 4) got.add(fall(booted));
            if (now == 5) boss.begin(Attack.INVERSION);
            if (now > 5 && lifted[0] == 0 && late.hasEffect(MobEffects.LEVITATION)) {
                lifted[0] = now;
                boss.discard();
                got.addAll(List.of(fall(bare), fall(booted), fall(booted)));
            }
            if (lifted[0] == 0 || now < lifted[0] + 141) return;
            got.add(fall(late));
            for (var player : List.of(bare, booted, late)) TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(got.equals(List.of(7F, 10F, 5F, 7F, 7F)), "antes, sem botas, depois da Inversão, a queda seguinte, 141 ticks depois: " + got);
            helper.succeed();
        });
    }
}
