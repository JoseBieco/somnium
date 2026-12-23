package dev.somnium.test;

import java.util.List;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.InsomniaNeedle;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.WeaverClone;
import dev.somnium.entity.DistortedVex;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public class WeaverPhaseTwoGameTest {
    static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(60)); }

    @GameTest(maxTicks = 400)
    public void clones(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 110);
        var player = arena.player(helper, 0, 0);
        var boss = WeaverGameTest.boss(arena, 200, 350);
        boolean[] harmless = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 60) boss.begin(Attack.CLONES);
            if (now == 90) {
                var clones = all(arena, WeaverClone.class);
                helper.assertTrue(clones.size() == 2, clones.size() + " cópias");
                double[] angles = all(arena, NightmareWeaver.class).stream().mapToDouble(w -> Math.toDegrees(Math.atan2(w.getZ() - arena.at(0, 0, 0).z, w.getX() - arena.at(0, 0, 0).x))).sorted().toArray();
                helper.assertTrue(Math.abs(angles[1] - angles[0] - 120) < 6 && Math.abs(angles[2] - angles[1] - 120) < 6, "ângulos " + java.util.Arrays.toString(angles));
                InsomniaNeedle.fan(clones.getFirst(), player.getBoundingBox().getCenter(), clones.getFirst().isHarmless());
                harmless[0] = clones.getFirst().isHarmless() && !boss.isHarmless();
            }
            if (now > 90 && now < 108) helper.assertTrue(player.getHealth() == 20, "a agulha da cópia feriu");
            if (now == 109) player.setGameMode(net.minecraft.world.level.GameType.CREATIVE); // sem alvo, ele não ataca por conta própria
            if (now == 315) helper.assertTrue(all(arena, WeaverClone.class).size() == 2, "sumiram cedo");
            if (now < 326) return;
            int left = all(arena, WeaverClone.class).size();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(left == 0 && harmless[0], left + " cópias depois de 240 ticks, inofensiva " + harmless[0]);
            helper.succeed();
        });
    }

    /** Cair na fase 3 durante o aviso cancela o que é só da fase 2. */
    @GameTest(maxTicks = 200)
    public void avisoInterrompido(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 154);
        var player = arena.player(helper, 0, 0);
        var boss = WeaverGameTest.boss(arena, 106, 350);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) boss.begin(Attack.CLONES);
            if (now == 10) boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 100);
            if (now < 40) return;
            int left = all(arena, WeaverClone.class).size(), phase = boss.phase();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(phase == 3 && left == 0, "fase " + phase + " com " + left + " cópias");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void acertarClone(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 111);
        var plain = arena.player(helper, 0, 0);
        var helmed = arena.player(helper, 2, 0);
        helmed.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WakefulnessItems.HELMET));
        var boss = WeaverGameTest.boss(arena, 200, 350);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) boss.split();
            if (now != 7) return;
            var level = arena.level();
            var clones = all(arena, WeaverClone.class);
            clones.get(0).hurtServer(level, level.damageSources().arrow(new Arrow(EntityTypes.ARROW, level), plain), 1);
            clones.get(1).hurtServer(level, level.damageSources().playerAttack(helmed), 1);
            var blind = plain.getEffect(MobEffects.BLINDNESS);
            String got = clones.stream().allMatch(Entity::isRemoved) + ", " + (blind == null ? 0 : blind.getDuration()) + ", " + helmed.hasEffect(MobEffects.BLINDNESS);
            TestPlayers.leave(plain);
            TestPlayers.leave(helmed);
            arena.close();
            helper.assertTrue(got.equals("true, 60, false"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void sino(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 112);
        var boss = WeaverGameTest.boss(arena, 200, 350);
        int[] open = {0};
        WeaverGameTest.ticks(helper, now -> {
            var level = arena.level();
            if (now == 60) boss.split();
            if (now == 65) BellEffects.ring(level, arena.at(18, 1, 0), BellEffects.Source.BELL);
            if (now == 67) helper.assertTrue(all(arena, WeaverClone.class).size() == 2 && !boss.isOpen(), "o sino comum funcionou");
            if (now == 70) BellEffects.ring(level, arena.at(18, 1, 0), BellEffects.Source.HAND_BELL);
            if (now == 71) helper.assertTrue(all(arena, WeaverClone.class).isEmpty() && boss.isOpen(), "o Sino de Mão não desfez");
            if (now == 90) BellEffects.ring(level, boss.position(), BellEffects.Source.HAND_BELL);
            if (now >= 71 && boss.isOpen()) open[0]++;
            if (now == 150) helper.assertTrue(Math.abs(open[0] - 50) <= 1, "aberto por " + open[0]);
            if (now == 160) boss.split();
            if (now == 162) BellEffects.ring(level, arena.at(0, 1, 18), BellEffects.Source.HAND_BELL);
            if (now < 164) return;
            boolean again = boss.isOpen() && all(arena, WeaverClone.class).isEmpty();
            arena.close();
            helper.assertTrue(again, "não valeu no uso seguinte");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 500)
    public void vexesESemRestos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 113);
        ServerPlayer player = arena.player(helper, 19, 0);
        var boss = WeaverGameTest.boss(arena, 200, 350);
        var wild = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 3, 5);
        wild.setNoAi(true);
        double[] far = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 10 || now == 60) boss.begin(Attack.CALL);
            var mine = all(arena, DistortedVex.class).stream().filter(v -> v.serves(boss)).toList();
            for (DistortedVex vex : mine) far[0] = Math.max(far[0], WeaverArena.distance(arena.floor(), vex.position()));
            if (now == 40 || now == 90) helper.assertTrue(mine.size() == 2 && mine.stream().noneMatch(Entity::shouldBeSaved), mine.size() + " Vexes");
            if (now == 395) boss.split();
            if (now == 400) boss.kill(arena.level());
            if (now < 403) return;
            int left = all(arena, WeaverClone.class).size() + mine.size();
            boolean kept = wild.isAlive() && wild.shouldBeSaved();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(left == 0 && kept && far[0] < 17, "sobraram " + left + ", o comum ficou " + kept + ", foram até " + far[0]);
            helper.succeed();
        });
    }
}
