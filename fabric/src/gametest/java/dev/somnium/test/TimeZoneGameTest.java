package dev.somnium.test;

import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.Direction;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public class TimeZoneGameTest {
    private static TimeZone zone(double radius, double factor) { return new TimeZone(radius, factor, factor, entity -> true); }

    private static boolean speeds(ServerPlayer player, double factor) {
        return Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.1 * factor) < 1e-4 && Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) - 4 * factor) < 1e-4;
    }

    @GameTest(maxTicks = 60)
    public void jogador(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 40);
        var player = arena.player(helper, 0, 0);
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now < 5) TimeZones.apply(arena.level(), player.position(), zone(5, 0.6));
            if (now == 4) {
                helper.assertTrue(speeds(player, 0.6), "dentro: " + player.getAttributeValue(Attributes.MOVEMENT_SPEED));
                var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
                player.saveWithoutId(saved);
                helper.assertFalse(saved.buildResult().toString().contains("time_zone"), "o modificador foi salvo");
            }
            if (now < 6) return;
            boolean free = speeds(player, 1);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(free, "ainda preso");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void dimensao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 41);
        var player = arena.player(helper, 0, 0);
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now < 5) TimeZones.apply(arena.level(), player.position(), zone(5, 0.6));
            if (now == 4) {
                helper.assertTrue(speeds(player, 0.6), "não entrou");
                Vec3 home = helper.absoluteVec(new Vec3(1, 2, 1));
                player.teleportTo(helper.getLevel(), home.x, home.y, home.z, java.util.Set.of(), 0, 0, true);
            }
            if (now < 5) return;
            boolean free = speeds(player, 1);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(free, "levou a lentidão para o outro mundo");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void voadores(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 42);
        Mob[] flyers = {arena.spawn(EntityTypes.VEX, -5, 5, 0), arena.spawn(SomniumEntities.ABYSSAL_PHANTOM, 5, 5, 0), arena.spawn(EntityTypes.PHANTOM, 0, 5, 5)};
        for (Mob mob : flyers) mob.setNoAi(true);
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            TimeZones.apply(arena.level(), arena.at(0, 5, 0), zone(12, 0.2));
            if (now < 3) return;
            for (Mob mob : flyers) {
                mob.setNoGravity(true);
                Vec3 before = mob.position();
                mob.move(MoverType.SELF, new Vec3(1, 0.5, 0));
                Vec3 moved = mob.position().subtract(before);
                helper.assertTrue(moved.distanceTo(new Vec3(0.2, 0.1, 0)) < 0.01, mob + " andou " + moved);
            }
            arena.close();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 260)
    public void degrau(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 43);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(0, 1, -8), arena.floor().offset(12, 1, 8))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
        var player = arena.player(helper, 9, 0);
        player.setPos(arena.at(9, 2, 0));
        var husk = arena.spawn(EntityTypes.HUSK, -4, 1, 0);
        int[] tick = {0};
        helper.onEachTick(() -> {
            TimeZones.apply(arena.level(), husk.position(), zone(3, 0.6));
            tick[0]++;
            if (husk.getX() < arena.at(2, 0, 0).x && tick[0] < 240) return;
            double y = husk.getY() - arena.at(0, 0, 0).y;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(y >= 2 && TimeZones.factorOf(husk) == 0.6, "altura " + y);
            helper.succeed();
        });
    }

    /** Duas auras: vale a mais lenta, e quando o dono dela some a outra continua. */
    @GameTest(maxTicks = 60)
    public void sobrepostas(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 44);
        var husk = arena.spawn(EntityTypes.HUSK, 0, 1, 0);
        husk.setNoAi(true);
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now < 5) TimeZones.apply(arena.level(), husk.position(), zone(5, 0.6));
            TimeZones.apply(arena.level(), husk.position(), zone(5, 1.3));
            if (now == 4) helper.assertTrue(TimeZones.factorOf(husk) == 0.6, "juntas: " + TimeZones.factorOf(husk));
            if (now < 6) return;
            double factor = TimeZones.factorOf(husk);
            arena.close();
            helper.assertTrue(factor == 1.3, "só a rápida: " + factor);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 80)
    public void flecha(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 45);
        double[] factors = {0, 0.4, 1.3};
        Arrow[] arrows = new Arrow[3];
        Vec3[] entry = new Vec3[3], last = new Vec3[3];
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            for (int i = 0; i < 3; i++) {
                Vec3 start = arena.at(-3, 6, i * 14 - 14);
                if (now == 0) {
                    arrows[i] = new Arrow(EntityTypes.ARROW, arena.level());
                    arrows[i].setPos(start);
                    arrows[i].setDeltaMovement(0.5, 0.1, 0);
                    arena.level().addFreshEntity(arrows[i]);
                }
                Arrow arrow = arrows[i];
                if (now < 10) TimeZones.apply(arena.level(), start, zone(8, factors[i]));
                if (now == 1) entry[i] = arrow.getDeltaMovement();
                if (now >= 3 && now <= 10) {
                    double step = arrow.position().distanceTo(last[i]), expected = entry[i].length() * factors[i];
                    helper.assertTrue(factors[i] == 0 ? step < 0.01 : Math.abs(step - expected) < expected * 0.05, "fator " + factors[i] + ": andou " + step + ", esperado " + expected);
                }
                if (now == 12) {
                    Vec3 speed = arrow.getDeltaMovement();
                    // Solta, ela já fez um tick normal: atrito de 1% e a gravidade de volta.
                    helper.assertTrue(Math.abs(speed.x - entry[i].x * 0.99) < 0.005 && !arrow.isNoGravity() && speed.y < entry[i].y, "fator " + factors[i] + " solta: " + speed + ", entrou com " + entry[i]);
                }
                last[i] = arrow.position();
            }
            if (now < 12) return;
            arena.close();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 120)
    public void noChao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 46);
        var arrow = new Arrow(EntityTypes.ARROW, arena.level());
        int[] tick = {-10};
        Vec3[] stuck = {null};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now == 0) {
                arrow.setPos(arena.at(0, 4, 0));
                arrow.setDeltaMovement(0.3, -1, 0);
                arena.level().addFreshEntity(arrow);
            }
            if (now == 30) stuck[0] = arrow.position();
            if (now >= 30 && now < 50) TimeZones.apply(arena.level(), arrow.position(), zone(5, 0.4));
            if (now < 70) return;
            double moved = arrow.position().distanceTo(stuck[0]);
            boolean floating = arrow.isNoGravity();
            arena.close();
            helper.assertTrue(moved < 1e-3 && !floating, "andou " + moved);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void posta(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 47);
        var husk = arena.spawn(EntityTypes.HUSK, 0, 1, 0);
        husk.setNoAi(true);
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) TimeZones.place(arena.level(), husk.position(), zone(5, 0.2), 20);
            double factor = TimeZones.factorOf(husk);
            helper.assertTrue(factor == (now >= 1 && now <= 20 ? 0.2 : 1), "no tick " + now + ": " + factor);
            if (now < 25) return;
            arena.close();
            helper.succeed();
        });
    }

    /** Bola de fogo e projétil de Shulker aceleram sozinhos a cada tick. Congelados, não podem; soltos, voltam a voar. */
    @GameTest(maxTicks = 120)
    public void projeteisQueAceleram(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 60);
        var level = arena.level();
        var husk = arena.spawn(EntityTypes.HUSK, 9, 1, 9);
        husk.setNoAi(true);
        Projectile[] shots = new Projectile[2];
        Vec3[] spots = new Vec3[2];
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) {
                shots[0] = new SmallFireball(level, husk, new Vec3(1, 0, 0));
                shots[1] = new ShulkerBullet(level, husk, husk, Direction.Axis.Y);
                for (int i = 0; i < 2; i++) {
                    shots[i].setPos(arena.at(-6, 3, i * 3 - 6));
                    level.addFreshEntity(shots[i]);
                }
            }
            if (now < 60) for (Projectile shot : shots) TimeZones.apply(level, shot.position(), zone(1, 0));
            if (now == 3) for (int i = 0; i < 2; i++) spots[i] = shots[i].position();
            if (now == 55) for (int i = 0; i < 2; i++) helper.assertTrue(shots[i].isAlive() && shots[i].position().distanceTo(spots[i]) < 0.2, shots[i] + " andou " + shots[i].position().distanceTo(spots[i]));
            if (now < 75) return;
            double[] moved = {shots[0].position().distanceTo(spots[0]), shots[1].position().distanceTo(spots[1])};
            for (Projectile shot : shots) shot.discard();
            arena.close();
            helper.assertTrue(moved[0] > 1 && moved[1] > 1, "não retomaram o voo: " + java.util.Arrays.toString(moved));
            helper.succeed();
        });
    }

    /** Sair do mundo com a flecha presa não pode deixá-la flutuando para sempre. */
    @GameTest(maxTicks = 60)
    public void salvaOVooOriginal(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 61);
        var arrow = new Arrow(EntityTypes.ARROW, arena.level());
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) {
                arrow.setPos(arena.at(-5, 5, 0));
                arrow.setDeltaMovement(1, 0, 0);
                arena.level().addFreshEntity(arrow);
            }
            TimeZones.apply(arena.level(), arrow.position(), zone(1, 0));
            if (now < 5) return;
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, arena.level().registryAccess());
            arrow.saveWithoutId(saved);
            var copy = new Arrow(EntityTypes.ARROW, arena.level());
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING, arena.level().registryAccess(), saved.buildResult()));
            double speed = arrow.getDeltaMovement().length();
            arrow.discard();
            arena.close();
            helper.assertTrue(!copy.isNoGravity() && copy.getDeltaMovement().length() > 0.9 && speed < 0.01, "salvou sem gravidade " + copy.isNoGravity() + ", velocidade " + copy.getDeltaMovement() + "; a original ficou com " + speed);
            helper.succeed();
        });
    }
}
