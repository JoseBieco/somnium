package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.boss.waker.ClockHand;
import dev.somnium.boss.waker.RollingGear;
import dev.somnium.boss.waker.TowerLayout;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerBird;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.boss.waker.WakerRules;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cada ataque do Despertador, com a resposta certa e com quem fica parado. */
public class WakerAttackGameTest {
    /** O ataque começa em 25; {@code each} recebe quantos ticks se passaram desde então, e a posição do jogador é dele. */
    private interface Script { boolean tick(NightmareArena arena, ServerPlayer player, int now); }

    private static void play(GameTestHelper helper, int slot, Attack attack, Script script) {
        var arena = WakerGameTest.mirante(helper, slot);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 25) player.setHealth(20);
            WakerGameTest.wake(arena, player, now);
            if (now == 25) WakerGameTest.boss(arena).begin(attack);
            if (now < 25 || script.tick(arena, player, now - 25)) return;
            WakerGameTest.close(arena, player);
            helper.succeed();
        });
    }

    private static void done(GameTestHelper helper, boolean right, String got) { helper.assertTrue(right, got); }

    private static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(30)); }

    @GameTest(maxTicks = 120)
    public void marteladaParado(GameTestHelper helper) {
        play(helper, 510, Attack.HAMMER, (arena, player, now) -> {
            if (now < 45) return true;
            done(helper, player.getHealth() == 14, "vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void marteladaPulando(GameTestHelper helper) {
        play(helper, 511, Attack.HAMMER, (arena, player, now) -> {
            double far = player.position().subtract(WakerGameTest.boss(arena).position()).horizontalDistance(), ring = 0.45 * (now - 19);
            player.setPos(arena.at(0, Math.abs(ring - far) < 1.6 ? 1.8 : 1, 6)); // um pulo de sete ticks
            if (now < 45) return true;
            done(helper, player.getHealth() == 20, "vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void mola(GameTestHelper helper) {
        play(helper, 512, Attack.SPRING, (arena, player, now) -> {
            if (now < 45) return true;
            done(helper, player.getHealth() == 13, "parado: vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void molaDesviada(GameTestHelper helper) {
        play(helper, 513, Attack.SPRING, (arena, player, now) -> {
            if (now > 14 && now <= 38) player.setPos(player.position().add(0.2, 0, 0));
            if (now < 45) return true;
            done(helper, player.getHealth() == 20, "desviou: vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 260)
    public void ponteirosParado(GameTestHelper helper) {
        play(helper, 514, Attack.HANDS, (arena, player, now) -> {
            if (now < 152) return true;
            done(helper, player.getHealth() == 10 && all(arena, ClockHand.class).isEmpty(), "vida " + player.getHealth() + ", ponteiros " + all(arena, ClockHand.class).size());
            return false;
        });
    }

    /** Anda à frente do longo, no passo de um jogador, e pula o curto. */
    @GameTest(maxTicks = 260)
    public void ponteirosAndando(GameTestHelper helper) {
        double[] fastest = {0};
        play(helper, 515, Attack.HANDS, (arena, player, now) -> {
            var hands = all(arena, ClockHand.class);
            if (now > 1 && now < 148 && hands.size() == 2) {
                var isLong = hands.stream().filter(ClockHand::isLong).findFirst().orElseThrow();
                var isShort = hands.stream().filter(hand -> !hand.isLong()).findFirst().orElseThrow();
                Vec3 out = player.position().subtract(arena.at(0, 1, 0));
                double at = Math.toDegrees(Math.atan2(out.z, out.x)), radius = 3.5, gap = WakerRules.wrap(at - (isLong.getYRot() + 90)), away = gap >= 0 ? 1 : -1;
                double want = Math.abs(gap) < 60 ? at + away * Math.min(3.6, 60 - Math.abs(gap)) : at;
                boolean jump = Math.abs(WakerRules.wrap(want - (isShort.getYRot() + 90))) < 20;
                Vec3 to = arena.at(radius * Math.cos(Math.toRadians(want)), jump ? 1.7 : 1, radius * Math.sin(Math.toRadians(want)));
                if (now > 20) fastest[0] = Math.max(fastest[0], to.subtract(player.position()).horizontalDistance());
                player.setPos(to);
            }
            if (now < 152) return true;
            done(helper, player.getHealth() == 20 && fastest[0] < 0.28, "vida " + player.getHealth() + ", passo " + fastest[0]);
            return false;
        });
    }

    @GameTest(maxTicks = 260)
    public void badaladas(GameTestHelper helper) {
        play(helper, 516, Attack.HOURS, (arena, player, now) -> {
            if (now < 40 + 86) return true;
            done(helper, player.getHealth() == 16, "parado: vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 100)
    public void cucoAcerta(GameTestHelper helper) {
        play(helper, 517, Attack.CUCKOO, (arena, player, now) -> {
            if (now < 40) return true;
            done(helper, player.getHealth() == 15 && all(arena, WakerBird.class).isEmpty(), "vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 100)
    public void cucoRebatido(GameTestHelper helper) {
        play(helper, 518, Attack.CUCKOO, (arena, player, now) -> {
            for (var bird : all(arena, WakerBird.class)) if (bird.distanceTo(player) < 3) bird.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            if (now < 45) return true;
            done(helper, player.getHealth() == 20 && WakerGameTest.boss(arena).isStunned(), "vida " + player.getHealth() + ", atordoado " + WakerGameTest.boss(arena).isStunned());
            return false;
        });
    }

    /** Quicam sem sair, e um golpe as manda para onde se olha. */
    @GameTest(maxTicks = 260)
    public void engrenagens(GameTestHelper helper) {
        double[] farthest = {0, 0};
        play(helper, 519, Attack.GEARS, (arena, player, now) -> {
            player.setHealth(20);
            var gears = all(arena, RollingGear.class);
            for (var gear : gears) farthest[0] = Math.max(farthest[0], gear.position().subtract(arena.at(0, 1, 0)).horizontalDistance());
            if (now == 60) {
                farthest[1] = gears.size();
                player.setYRot(123);
                gears.getFirst().hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
                farthest[1] += gears.getFirst().getYRot() == 123 ? 0 : 10;
            }
            if (now < 170) return true;
            done(helper, farthest[0] > 11 && farthest[0] < TowerLayout.RADIUS && farthest[1] == 3 && gears.isEmpty(), "longe " + farthest[0] + ", rodas " + farthest[1] + ", sobraram " + gears.size());
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void darCorda(GameTestHelper helper) {
        play(helper, 520, Attack.WIND, (arena, player, now) -> {
            Waker boss = WakerGameTest.boss(arena);
            if (now == 59) WakerGameTest.hit(arena, player, WakerPart.Kind.KEY);
            if (now < 61) return true;
            done(helper, boss.isStunned() && boss.attack() == null, "atordoado " + boss.isStunned() + ", ataque " + boss.attack());
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void maisCincoMinutos(GameTestHelper helper) {
        float[] seen = new float[2];
        play(helper, 521, Attack.SNOOZE, (arena, player, now) -> {
            Waker boss = WakerGameTest.boss(arena);
            if (now == 0) boss.setHealth(100);
            if (now == 82) {
                seen[0] = boss.getHealth();
                WakerGameTest.hit(arena, player, WakerPart.Kind.RIGHT_BELL);
                seen[1] = boss.isStunned() ? 1 : 0;
            }
            if (now < 85) return true;
            done(helper, seen[0] >= 124 && seen[0] <= 142 && seen[1] == 1 && boss.attack() == null, "vida " + seen[0] + ", acordou " + seen[1]);
            return false;
        });
    }

    /** Mil golpes de todos os tipos, na beira: o parapeito segura todo mundo. */
    @GameTest(maxTicks = 700)
    public void ninguemCaiDaTorre(GameTestHelper helper) {
        var arena = WakerGameTest.mirante(helper, 522);
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            double far = Math.hypot(x, z);
            if (far <= 12.4 || far > 13.7) continue;
            BlockPos pos = arena.floor().offset(x, 1, z);
            arena.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            arena.level().setBlockAndUpdate(pos.above(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
        var crowd = new ArrayList<LivingEntity>();
        for (int i = 0; i < 25; i++) {
            double angle = Math.PI * 2 * i / 25;
            var victim = arena.spawn(EntityTypes.VILLAGER, 11.5 * Math.cos(angle), 1, 11.5 * Math.sin(angle));
            victim.removeAllGoals(goal -> true);
            victim.getBrain().removeAllBehaviors();
            crowd.add(victim);
        }
        var kinds = List.of(Attack.HAMMER, Attack.SPRING, Attack.HANDS, Attack.CUCKOO, Attack.GEARS, Attack.HOURS);
        int[] hits = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now >= 10 && now % 12 == 10 && hits[0] < 1000) for (var victim : crowd) {
                victim.setHealth(20);
                float before = victim.getHealth();
                WakerGameTest.boss(arena).strike(arena.level(), victim, kinds.get(hits[0] % kinds.size()));
                if (victim.getHealth() < before) hits[0]++;
            }
            if (hits[0] < 1000 || now % 12 != 9) return;
            var out = crowd.stream().filter(victim -> !victim.isAlive() || victim.position().subtract(arena.at(0, 1, 0)).horizontalDistance() > 13 || victim.getY() < arena.at(0, 0.9, 0).y).map(victim -> victim.position().subtract(arena.at(0, 1, 0))).toList();
            WakerGameTest.close(arena);
            helper.assertTrue(out.isEmpty(), out.size() + " fora em " + hits[0] + " golpes: " + out);
            helper.succeed();
        });
    }

    /** Em cima de três blocos: pular livra dos golpes no chão, morar no alto não. */
    private static void perch(GameTestHelper helper, int slot, Attack attack, int until) {
        play(helper, slot, attack, (arena, player, now) -> {
            BlockPos top = arena.floor().offset(0, 3, 6);
            if (now == 0) for (int y = 0; y < 3; y++) arena.level().setBlockAndUpdate(top.below(y), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            player.teleportTo(top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5);
            player.setOnGround(true);
            if (now < until && player.getHealth() == 20) return true;
            float left = player.getHealth();
            for (int y = 0; y < 3; y++) arena.level().removeBlock(top.below(y), false);
            done(helper, left < 20, "no alto, " + attack + " não o alcança");
            return false;
        });
    }

    @GameTest(maxTicks = 150)
    public void molaAlcancaPoleiro(GameTestHelper helper) { perch(helper, 541, Attack.SPRING, 60); }

    @GameTest(maxTicks = 250)
    public void badaladasAlcancamPoleiro(GameTestHelper helper) { perch(helper, 542, Attack.HOURS, 180); }

    /** Vencido, as engrenagens que ainda rolavam somem. */
    @GameTest(maxTicks = 150)
    public void nadaFereDepoisDaVitoria(GameTestHelper helper) {
        play(helper, 543, Attack.GEARS, (arena, player, now) -> {
            player.setHealth(20);
            if (now == 40) {
                WakerGameTest.boss(arena).setHealth(1);
                WakerGameTest.boss(arena).setInvulnerableTime(0);
                WakerGameTest.hit(arena, player, WakerPart.Kind.KEY);
            }
            if (now < 43) return true;
            done(helper, !WakerGameTest.hub(arena).isFighting() && all(arena, RollingGear.class).isEmpty(), "engrenagens depois da vitória: " + all(arena, RollingGear.class).size());
            return false;
        });
    }
}
