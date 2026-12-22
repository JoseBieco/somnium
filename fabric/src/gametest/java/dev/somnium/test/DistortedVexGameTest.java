package dev.somnium.test;

import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.DistortedVex;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class DistortedVexGameTest {
    @GameTest(maxTicks = 200)
    public void atordoado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 22);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(2, 1, -3), arena.floor().offset(2, 4, 3))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
        var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 4, 0);
        var player = arena.player(helper, 0.5, 0);
        int[] tick = {0};
        helper.onEachTick(() -> {
            int now = ++tick[0] - 10;
            if (now < 0) return;
            player.doTick();
            if (now == 0) {
                vex.setPos(arena.at(0, 4, 0));
                vex.setDeltaMovement(Vec3.ZERO);
                vex.stun(arena.level(), DistortedVex.STUN_TICKS);
            }
            if (now == 30) {
                helper.assertTrue(vex.onGround(), "não caiu: " + vex.position());
                vex.setDeltaMovement(2, 0, 0);
            }
            if (now == 58) helper.assertTrue(vex.isStunned() && player.getHealth() == 20 && vex.getX() < arena.at(1.5, 0, 0).x, "atordoado " + vex.isStunned() + ", vida " + player.getHealth() + ", em " + vex.position());
            if (now < 62) return;
            boolean over = !vex.isStunned() && vex.isNoGravity();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(over, "ainda atordoado");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 120)
    public void dentroDaParede(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 23);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-1, 1, -1), arena.floor().offset(1, 3, 1))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
        var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 2, 0);
        int[] tick = {0};
        helper.onEachTick(() -> {
            int now = ++tick[0] - 10;
            if (now == 0) {
                vex.setPos(arena.at(0, 2, 0));
                vex.stun(arena.level(), DistortedVex.STUN_TICKS);
            }
            if (now >= 1 && now <= 58) helper.assertTrue(arena.level().noCollision(vex), "dentro do bloco no tick " + now + ": " + vex.position());
            if (now < 60) return;
            float health = vex.getHealth();
            arena.close();
            helper.assertTrue(health == 14, "vida " + health);
            helper.succeed();
        });
    }

    /** Fechado em pedra por todos os lados: não há para onde ir, então ele não pode sufocar nem cair. */
    @GameTest(maxTicks = 120)
    public void emparedado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 24);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-6, 1, -6), arena.floor().offset(6, 13, 6))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2 | 16);
        var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 7, 0);
        int[] tick = {0};
        helper.onEachTick(() -> {
            int now = ++tick[0] - 10;
            if (now == 0) {
                vex.setPos(arena.at(0, 7, 0));
                vex.stun(arena.level(), DistortedVex.STUN_TICKS);
            }
            if (now < 58) return;
            boolean stunned = vex.isStunned();
            double moved = vex.position().distanceTo(arena.at(0, 7, 0));
            float health = vex.getHealth();
            arena.close();
            helper.assertTrue(stunned && moved < 1 && health == 14, "atordoado " + stunned + ", andou " + moved + ", vida " + health);
            helper.succeed();
        });
    }

    @GameTest
    public void sinos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 25);
        for (var source : BellEffects.Source.values()) for (int distance : new int[] {16, 17}) {
            var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 3, 0);
            BellEffects.ring(arena.level(), vex.position().add(distance, 0, 0), source);
            helper.assertTrue(vex.isStunned() == (distance == 16 && source != BellEffects.Source.NOTE_BLOCK), source + " a " + distance);
            vex.discard();
        }
        // O Vex do jogo não liga para sinos.
        var common = arena.spawn(EntityTypes.VEX, 0, 3, 0);
        BellEffects.ring(arena.level(), common.position(), BellEffects.Source.BELL);
        boolean solid = ((dev.somnium.entity.Solidify) common).somnium$isSolid();
        arena.close();
        helper.assertTrue(!solid, "sino afetou o Vex do jogo");
        helper.succeed();
    }

    @GameTest
    public void ametista(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 26);
        var player = arena.player(helper, 0, 0);
        for (int distance : new int[] {0, 8, 9}) { // 0: sem Vex nenhum
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD, 5));
            var vex = distance == 0 ? null : arena.spawn(SomniumEntities.DISTORTED_VEX, distance, 1, 0);
            player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
            int left = player.getMainHandItem().getCount();
            helper.assertTrue(left == (distance == 8 ? 4 : 5) && (vex == null || vex.isStunned() == (distance == 8)), "a " + distance + " sobraram " + left);
            if (vex != null) vex.discard();
        }
        TestPlayers.leave(player);
        arena.close();
        helper.succeed();
    }

    @GameTest(maxTicks = 1300)
    public void semPrazo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 27);
        var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 0, 3, 0);
        helper.startSequence().thenIdle(1200).thenExecute(() -> {
            float health = vex.getHealth();
            boolean armed = !vex.getMainHandItem().isEmpty();
            arena.close();
            helper.assertTrue(health == 14 && !armed, "vida " + health + ", armado " + armed);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 130)
    public void allayFoge(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 28);
        CloudAllay allay = arena.spawn(SomniumEntities.CLOUD_ALLAY, 0, 2, 0);
        var vex = arena.spawn(SomniumEntities.DISTORTED_VEX, 10, 2, 0);
        vex.setNoAi(true);
        helper.startSequence().thenIdle(100).thenExecute(() -> {
            double distance = allay.distanceTo(vex);
            arena.close();
            helper.assertTrue(distance > 13, "a " + distance);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 230)
    public void allayPresoNaoArrebentaAGuia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 29);
        CloudAllay allay = arena.spawn(SomniumEntities.CLOUD_ALLAY, 0, 2, 0), holder = arena.spawn(SomniumEntities.CLOUD_ALLAY, 0, 1, 1);
        holder.setNoAi(true);
        allay.setLeashedTo(holder, true);
        arena.spawn(SomniumEntities.DISTORTED_VEX, 4, 2, 0).setNoAi(true);
        helper.startSequence().thenIdle(200).thenExecute(() -> {
            boolean leashed = allay.isLeashed();
            arena.close();
            helper.assertTrue(leashed, "a guia arrebentou");
        }).thenSucceed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 30, SomniumEntities.DISTORTED_VEX, Items.AMETHYST_SHARD, 100, (min, max) -> min == 0 && max >= 1 && max <= 4);
    }
}
