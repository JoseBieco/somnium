package dev.somnium.test;

import java.util.List;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.RoomLayout;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public class HideoutGameTest {
    @GameTest(maxTicks = 600)
    public void segurarTranca(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 345);
        var player = arena.player(helper, 9, 0);
        int[] shutAt = {0};
        WeaverGameTest.ticks(helper, now -> {
            var box = BogeymanGameTest.box(arena);
            if (now == 5) {
                helper.assertTrue(box.hideouts().size() == 5 && box.hideouts().stream().filter(Hideout::isBed).count() == 1, "esconderijos: " + box.hideouts());
                player.interactOn(box.hideouts().getFirst(), InteractionHand.MAIN_HAND, Vec3.ZERO);
                BogeymanGameTest.wind(arena, player);
                box.boss().setNoAi(true);
            }
            if (now < 10) return;
            Hideout east = box.hideouts().get(1);
            if (now <= 30 && now % 4 == 2) player.interactOn(east, InteractionHand.MAIN_HAND, Vec3.ZERO); // o jogo repete o uso a cada 4 ticks
            if (now == 29) helper.assertFalse(east.isShut(), "trancou cedo");
            if (now == 30) helper.assertTrue(east.isShut(), "20 ticks não trancaram");
            if (now == 329) helper.assertTrue(east.isShut(), "abriu cedo");
            if (now != 331) return;
            boolean open = !east.isShut();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(open, "300 ticks depois, continua trancado");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void pararZera(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 346);
        var first = arena.player(helper, 9, 0);
        var second = arena.player(helper, 9, 1);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                BogeymanGameTest.wind(arena, first);
                BogeymanGameTest.box(arena).boss().setNoAi(true);
            }
            if (now < 10) return;
            var hideouts = BogeymanGameTest.box(arena).hideouts();
            // Um para por 11 ticks no meio; no outro armário, dois jogadores seguram 10 ticks cada.
            if (now <= 20 || now >= 32 && now <= 42) hideouts.get(1).hold(first);
            if (now <= 20) hideouts.get(0).hold(first);
            if (now > 20 && now <= 31) hideouts.get(0).hold(second);
            if (now != 43) return;
            boolean any = hideouts.get(0).isShut() || hideouts.get(1).isShut();
            BogeymanGameTest.close(arena, first, second);
            helper.assertFalse(any, "trancou sem 20 ticks seguidos da mesma pessoa");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void trancarComEleDentro(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 347);
        var player = arena.player(helper, 9, 6);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 5) return;
            var box = BogeymanGameTest.box(arena);
            if (now == 5) BogeymanGameTest.wind(arena, player);
            Bogeyman boss = box.boss();
            Hideout north = box.hideouts().get(0), west = box.hideouts().get(3);
            if (now == 6) {
                boss.enter(west);
                north.shut();
                helper.assertTrue(boss.isHidden() && !boss.isStunned(), "o armário errado mexeu com ele");
                west.shut();
                helper.assertTrue(!boss.isHidden() && boss.isStunned() && boss.position().distanceTo(west.mouth()) < 0.1, "não saiu: " + boss.position().subtract(arena.at(0, 0, 0)));
                boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
                for (var lamp : RoomLayout.LAMPS) dev.somnium.block.GiantLampBlock.set(arena.level(), arena.floor().offset(lamp), false);
            }
            if (now == 60) {
                boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 10);
                helper.assertTrue(boss.getHealth() == boss.getMaxHealth() - 10 && boss.position().distanceTo(west.mouth()) < 0.5, "atordoado, ficou com " + boss.getHealth());
            }
            if (now == 84) helper.assertTrue(boss.isStunned(), "acordou cedo");
            if (now != 88) return;
            boolean awake = !boss.isStunned();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(awake, "atordoado por mais de 80 ticks");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void jogadorNoVao(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 348);
        var inWardrobe = arena.player(helper, 12, 0);
        var underBed = arena.player(helper, 0, -5);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                BogeymanGameTest.wind(arena, inWardrobe);
                BogeymanGameTest.box(arena).boss().setNoAi(true);
            }
            if (now != 6) return;
            var hideouts = BogeymanGameTest.box(arena).hideouts();
            hideouts.get(1).shut();
            hideouts.get(4).shut();
            String wrong = "";
            for (var player : List.of(inWardrobe, underBed)) {
                if (!arena.level().noCollision(player)) wrong += " preso em " + player.position().subtract(arena.at(0, 0, 0));
                if (player.getHealth() < player.getMaxHealth()) wrong += " ferido";
            }
            boolean moved = inWardrobe.getX() < arena.at(12, 0, 0).x - 1 && underBed.getZ() > arena.at(0, 0, -4).z;
            BogeymanGameTest.close(arena, inWardrobe, underBed);
            helper.assertTrue(wrong.isEmpty() && moved, wrong + ", saíram " + moved);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 600)
    public void todosTrancados(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 349);
        var player = arena.player(helper, 5, 5);
        int[] idle = {0, 0}, attacks = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now < 5) return;
            var box = BogeymanGameTest.box(arena);
            if (box == null) return; // já falhou e fechou
            if (now == 5) BogeymanGameTest.wind(arena, player);
            box.hideouts().forEach(Hideout::shut);
            var boss = box.boss();
            boss.setHealth(boss.getMaxHealth());
            if (now > 8) helper.assertTrue(!boss.isHidden() && RoomLayout.isInside(box.center(), boss.position()) && arena.level().noCollision(boss), "tick " + now + ": sumiu ou saiu em " + boss.position().subtract(arena.at(0, 0, 0)));
            if (boss.attackTick() == 0 && boss.attack() != null) attacks[0]++;
            idle[0] = now < 60 || boss.attack() != null || boss.isStunned() ? 0 : idle[0] + 1;
            idle[1] = Math.max(idle[1], idle[0]);
            if (now < 500) return;
            BogeymanGameTest.close(arena, player);
            // Os ataques vão de 40 a mais de 100 ticks: o que não pode sobrar é descanso entre eles.
            helper.assertTrue(attacks[0] >= 5 && idle[1] <= 40, attacks[0] + " ataques, maior descanso " + idle[1]);
            helper.succeed();
        });
    }

    /** De dentro de um esconderijo aberto, a mira passa por ele e chega a quem está fora, em qualquer ordem que o jogo os ache. */
    @GameTest
    public void deDentroAcertaForaDele(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 644);
        var player = arena.player(helper, 0, 0);
        var golem = arena.spawn(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, 0, 1, 4);
        var hideout = dev.somnium.registry.SomniumEntities.HIDEOUT.create(arena.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        hideout.setPos(arena.at(0, 1, 0));
        arena.level().addFreshEntity(hideout);
        var eye = player.getEyePosition();
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, eye, eye.add(0, 0, 5), player.getBoundingBox().inflate(6), net.minecraft.world.entity.Entity::isPickable, 25);
        boolean inside = hideout.getBoundingBox().contains(eye);
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(inside && hit != null && hit.getEntity() == golem, "dentro " + inside + ", acertou " + (hit == null ? null : hit.getEntity()));
        helper.succeed();
    }
}
