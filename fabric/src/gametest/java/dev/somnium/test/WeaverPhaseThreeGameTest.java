package dev.somnium.test;

import dev.somnium.block.DialStoneBlock;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.WeaverArena;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class WeaverPhaseThreeGameTest {
    /** A altura do pulo e a queda são conferidas no cliente, que é quem move o jogador. */
    @GameTest(maxTicks = 100)
    public void inversao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 120);
        var players = new ServerPlayer[] {arena.player(helper, 0, 0), arena.player(helper, 2, 0), arena.player(helper, 4, 0)};
        players[1].setItemSlot(EquipmentSlot.LEGS, new ItemStack(WakefulnessItems.LEGGINGS));
        players[2].setPos(arena.at(29, 1, 0));
        var boss = WeaverGameTest.boss(arena, 100, 350);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) boss.begin(Attack.INVERSION);
            if (now == 27) helper.assertTrue(!players[0].hasEffect(MobEffects.LEVITATION), "subiu durante o aviso");
            if (now != 31) return;
            var plain = players[0].getEffect(MobEffects.LEVITATION);
            var short_ = players[1].getEffect(MobEffects.LEVITATION);
            String got = (plain == null ? "nada" : plain.getAmplifier() + " por " + (plain.getDuration() > 37)) + ", " + (short_ == null ? "nada" : short_.getDuration() > 17 && short_.getDuration() <= 20) + ", " + players[2].hasEffect(MobEffects.LEVITATION);
            for (ServerPlayer player : players) TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(got.equals("5 por true, true, false"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void bolsoes(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 121);
        var player = arena.player(helper, 6, 0);
        var boss = WeaverGameTest.boss(arena, 100, 350);
        Arrow[] arrows = new Arrow[3];
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) boss.begin(Attack.POCKETS);
            if (now == 30) player.setGameMode(net.minecraft.world.level.GameType.CREATIVE); // sem alvo, ele não ataca por conta própria
            if (now == 35) for (int i = 0; i < 2; i++) arrows[i] = shoot(arena, arena.at(i == 0 ? 6 : -6, 3, 0));
            if (now == 38) {
                double[] factors = {TimeZones.factorOf(arrows[0]), TimeZones.factorOf(arrows[1]), TimeZones.factorOf(player)};
                helper.assertTrue(java.util.Arrays.equals(factors, new double[] {0.15, 0.15, 1}), java.util.Arrays.toString(factors));
            }
            if (now == 195) arrows[2] = shoot(arena, arena.at(6, 3, 0)); // 160 ticks depois do começo, em 185
            if (now != 198) return;
            double after = TimeZones.factorOf(arrows[2]);
            boss.thicken(java.util.List.of(arena.at(0, 5, 0)));
            boss.kill(arena.level());
            helper.runAfterDelay(3, () -> {
                double dead = TimeZones.factorOf(shoot(arena, arena.at(0, 5, 0)));
                TestPlayers.leave(player);
                arena.close();
                helper.assertTrue(after == 1 && dead == 1, "depois do prazo " + after + ", com ele morto " + dead);
                helper.succeed();
            });
        });
    }

    private static Arrow shoot(NightmareArena arena, Vec3 from) {
        var arrow = new Arrow(EntityTypes.ARROW, arena.level());
        arrow.setPos(from);
        arrow.setDeltaMovement(0, 0.6, 0);
        arena.level().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(maxTicks = 500)
    public void espiral(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 122);
        var player = arena.player(helper, 6, 0);
        var boss = WeaverGameTest.boss(arena, 100, 350);
        int[] seen = new int[3]; // mergulhos, ticks aberto, golpes
        boolean[] was = {false};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) boss.begin(Attack.SPIRAL);
            if (now < 5) return;
            boolean dives = boss.act() == dev.somnium.boss.NightmareWeaver.Act.DIVE;
            if (dives && !was[0]) seen[0]++;
            was[0] = dives;
            if (player.getHealth() < 20) {
                helper.assertTrue(player.getHealth() == 8, "o golpe tirou " + (20 - player.getHealth()));
                seen[2]++;
                player.setHealth(20);
                player.damageCooldownTime = 0;
            }
            if (boss.isOpen() && seen[1]++ == 40) {
                player.setPos(arena.at(3, 1, 0));
                boolean near = player.isWithinEntityInteractionRange(boss, 0); // antes do golpe: o empurrão dos mergulhos ainda move o jogador
                float hit = WeaverGameTest.hit(player, boss, new ItemStack(Items.DIAMOND_SWORD));
                helper.assertTrue(near && Math.abs(hit - 6.3) < 0.03 && WeaverArena.distance(arena.floor(), boss.position()) < 0.1, "exausto, ao alcance " + near + ", levou " + hit + " em " + boss.position());
            }
            if (seen[1] == 0 || boss.isOpen()) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(seen[0] == 3 && seen[2] == 3 && Math.abs(seen[1] - 90) <= 1, "mergulhos " + seen[0] + ", golpes " + seen[2] + ", aberto " + seen[1]);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 700)
    public void luz(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 123);
        var player = arena.player(helper, 3, 0);
        BlockPos hour = arena.floor().offset(14, 3, 0), hand = arena.floor().offset(5, 0, 0), plain = arena.floor().offset(6, 0, 0);
        arena.level().setBlock(hour, SomniumBlocks.DIAL_STONE.defaultBlockState().setValue(DialStoneBlock.PART, DialStoneBlock.HOUR), 2);
        arena.level().setBlock(hand, SomniumBlocks.DIAL_STONE.defaultBlockState().setValue(DialStoneBlock.PART, DialStoneBlock.HAND), 2);
        arena.level().setBlock(plain, SomniumBlocks.DIAL_STONE.defaultBlockState(), 2);
        WeaverAltarGameTest.altar(arena);
        java.util.function.Supplier<String> lit = () -> {
            StringBuilder on = new StringBuilder();
            for (BlockPos pos : new BlockPos[] {hour, hand, plain}) {
                var state = arena.level().getBlockState(pos);
                on.append(state.getValue(DialStoneBlock.LIT) ? 1 : 0);
                if (state.getLightEmission() != 0) on.append("ilumina");
            }
            return on.toString();
        };
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) WeaverAltarGameTest.touch(arena, player, WeaverAltarGameTest.hourglass());
            if (now == 7) helper.assertTrue(lit.get().equals("000"), "aceso na fase 1: " + lit.get());
            if (now == 8) phaseThree(arena);
            if (now == 11) helper.assertTrue(lit.get().equals("110"), "fase 3: " + lit.get());
            if (now == 12) player.setPos(arena.at(100, 1, 0));
            if (now == 225) helper.assertTrue(lit.get().equals("000"), "abandonado: " + lit.get());
            if (now == 226) {
                player.setPos(arena.at(3, 1, 0));
                WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
                phaseThree(arena);
            }
            if (now == 230) helper.assertTrue(lit.get().equals("110"), "retomado: " + lit.get());
            if (now == 231) {
                WeaverAltarGameTest.bosses(arena).getFirst().kill(arena.level());
                WeaverAltarGameTest.reload(arena); // salvo ainda aceso
            }
            if (now < 235) return;
            String dead = lit.get();
            TestPlayers.leave(player);
            arena.level().removeBlock(arena.floor().above(), false);
            arena.close();
            helper.assertTrue(dead.equals("000"), "morto: " + dead);
            helper.succeed();
        });
    }

    /** Um altar salvo com pouca vida volta direto na última fase. */
    private static void phaseThree(NightmareArena arena) {
        WeaverAltarGameTest.bosses(arena).getFirst().setHealth(100);
        WeaverAltarGameTest.altar(arena).tick(arena.level());
        WeaverAltarGameTest.reload(arena);
    }
}
