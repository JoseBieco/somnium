package dev.somnium.test;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.InsomniaNeedle;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.attack.Dive;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class WeaverPhaseOneGameTest {
    private static NightmareWeaver boss(NightmareArena arena, double x) {
        var boss = WeaverGameTest.boss(arena, 350, 350);
        boss.setPos(arena.at(x, 8, 0));
        return boss;
    }

    private static java.util.List<InsomniaNeedle> needles(NightmareArena arena) { return arena.level().getEntitiesOfClass(InsomniaNeedle.class, new AABB(arena.floor()).inflate(60)); }

    private static void shield(ServerPlayer player, Vec3 from) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, from);
        player.setYHeadRot(player.getYRot());
        if (!player.isUsingItem()) {
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.OFF_HAND);
        }
        player.doTick();
    }

    private static void wall(NightmareArena arena, int x, int height, net.minecraft.world.level.block.Block block) {
        for (int z = -3; z <= 3; z++) for (int y = 1; y <= height; y++) arena.level().setBlock(arena.floor().offset(x, y, z), block.defaultBlockState(), 2);
    }

    @GameTest(maxTicks = 100)
    public void agulhas(GameTestHelper helper) { needleTest(helper, 90, 7, false, false); }

    @GameTest(maxTicks = 100)
    public void agulhasNoEscudo(GameTestHelper helper) { needleTest(helper, 91, 0, true, false); }

    @GameTest(maxTicks = 100)
    public void agulhasNoPilar(GameTestHelper helper) { needleTest(helper, 92, 0, false, true); }

    private static void needleTest(GameTestHelper helper, int slot, float wanted, boolean shield, boolean pillar) {
        var arena = NightmareArena.open(helper, slot);
        var player = arena.player(helper, 8, 0);
        var boss = boss(arena, -10);
        if (pillar) wall(arena, 6, 6, SomniumBlocks.DIAL_STONE);
        WeaverGameTest.ticks(helper, now -> {
            if (shield) shield(player, boss.position());
            if (now > 5 && now < 24) boss.setPos(arena.at(-10, 8, 0));
            if (now == 6) boss.begin(Attack.NEEDLES);
            if (now == 21) helper.assertTrue(needles(arena).isEmpty(), "atirou antes do aviso acabar");
            if (now == 23) {
                var flying = needles(arena);
                helper.assertTrue(flying.size() == 5, flying.size() + " agulhas");
                double[] yaws = flying.stream().mapToDouble(n -> Math.toDegrees(Math.atan2(n.getDeltaMovement().z, n.getDeltaMovement().x))).sorted().toArray();
                for (int i = 1; i < 5; i++) helper.assertTrue(Math.abs(yaws[i] - yaws[i - 1] - 10) < 0.5, "leque de " + java.util.Arrays.toString(yaws));
            }
            if (now < 80) return;
            float health = player.getHealth();
            boolean left = !needles(arena).isEmpty();
            wall(arena, 6, 6, Blocks.AIR);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(20 - health == wanted && !left, "tirou " + (20 - health) + ", sobrou agulha " + left);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 160)
    public void teia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 93);
        var inside = arena.player(helper, 0, 0);
        var beside = arena.player(helper, 6, 6);
        var boss = boss(arena, -10);
        TemporalWeb[] web = {null};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                web[0] = TemporalWeb.weave(arena.level(), boss, inside.position());
                double along = 2;
                beside.setPos(web[0].isDiagonal() ? arena.at((along + 1) * Math.sqrt(.5), 1, (along - 1) * Math.sqrt(.5)) : arena.at(along, 1, 1));
            }
            if (now == 33) helper.assertTrue(inside.getHealth() == 20, "feriu durante o aviso");
            if (now == 40) {
                var slow = inside.getEffect(MobEffects.SLOWNESS);
                helper.assertTrue(inside.getHealth() == 15 && slow != null && slow.getAmplifier() == 1 && slow.getDuration() > 45, "vida " + inside.getHealth() + ", " + slow);
            }
            if (now == 90) helper.assertTrue(web[0].isAlive(), "sumiu cedo");
            if (now < 100) return;
            String got = inside.getHealth() + ", " + beside.getHealth() + ", " + web[0].isRemoved();
            TestPlayers.leave(inside);
            TestPlayers.leave(beside);
            arena.close();
            helper.assertTrue(got.equals("15.0, 20.0, true"), got);
            helper.succeed();
        });
    }

    /** Roda um mergulho e devolve quanto o jogador perdeu; {@code each} recebe os ticks desde o começo do aviso. */
    private static void dive(GameTestHelper helper, NightmareArena arena, ServerPlayer player, NightmareWeaver boss, java.util.function.IntConsumer each) {
        WeaverGameTest.ticks(helper, now -> {
            if (now == 8) {
                boss.setPos(arena.at(-8, 8, 0)); // a órbita começa num ângulo sorteado
                boss.begin(Attack.DIVE);
            }
            each.accept(now - 8);
        });
    }

    private static void end(GameTestHelper helper, NightmareArena arena, ServerPlayer player, boolean ok, String why) {
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(ok, why);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void mergulho(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 94);
        var player = arena.player(helper, 6, 0);
        var boss = boss(arena, -8);
        dive(helper, arena, player, boss, now -> {
            if (now == 23) helper.assertTrue(player.getHealth() == 20, "feriu no aviso");
            if (now == 60) end(helper, arena, player, player.getHealth() == 8 && !boss.isOpen(), "vida " + player.getHealth() + ", aberto " + boss.isOpen());
        });
    }

    @GameTest(maxTicks = 200)
    public void erro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 95);
        var player = arena.player(helper, 6, 0);
        var boss = boss(arena, -8);
        int[] open = {0};
        dive(helper, arena, player, boss, now -> {
            if (now == 10) player.setPos(arena.at(6, 1, 2));
            if (boss.isOpen()) {
                open[0]++;
                double up = boss.getY() - arena.at(0, 1, 0).y;
                helper.assertTrue(Math.abs(up - 1.5) < 0.01 && Math.abs(boss.getX() - arena.at(6, 0, 0).x) < 0.01, "pairou em " + boss.position());
            }
            if (now == 105) end(helper, arena, player, player.getHealth() == 20 && Math.abs(open[0] - 50) <= 1, "vida " + player.getHealth() + ", aberto " + open[0]);
        });
    }

    @GameTest(maxTicks = 100)
    public void escudoNoMergulho(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 96);
        var player = arena.player(helper, 6, 0);
        var boss = boss(arena, -8);
        dive(helper, arena, player, boss, now -> {
            if (now < 45) shield(player, arena.at(-8, 3, 0));
            if (now == 45) end(helper, arena, player, player.getHealth() == 20 && boss.isOpen(), "vida " + player.getHealth() + ", aberto " + boss.isOpen());
        });
    }

    @GameTest(maxTicks = 100)
    public void pilar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 97);
        var player = arena.player(helper, 7, 0);
        var boss = boss(arena, -8);
        wall(arena, 4, 6, SomniumBlocks.DIAL_STONE);
        dive(helper, arena, player, boss, now -> {
            if (now != 50) return;
            int standing = 0;
            for (int z = -3; z <= 3; z++) for (int y = 1; y <= 6; y++) if (arena.level().getBlockState(arena.floor().offset(4, y, z)).is(SomniumBlocks.DIAL_STONE)) standing++;
            wall(arena, 4, 6, Blocks.AIR);
            end(helper, arena, player, standing == 42 && player.getHealth() == 20 && boss.isOpen() && boss.getX() < arena.at(4, 0, 0).x, "pilar " + standing + ", vida " + player.getHealth() + ", aberto " + boss.isOpen() + " em " + boss.position());
        });
    }

    @GameTest(maxTicks = 100)
    public void caixa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 98);
        var player = arena.player(helper, 6, 0);
        var boss = boss(arena, -8);
        for (BlockPos pos : BlockPos.betweenClosed(5, 1, -1, 7, 3, 1)) if (pos.getX() != 6 || pos.getZ() != 0 || pos.getY() == 3) arena.level().setBlock(arena.floor().offset(pos), Blocks.COBBLESTONE.defaultBlockState(), 2);
        dive(helper, arena, player, boss, now -> {
            // Num tick só a regra muda, porque ela é do servidor inteiro.
            if (now != 60) return;
            boolean broken = arena.level().getBlockState(arena.floor().offset(6, 3, 0)).isAir() && arena.level().getBlockState(arena.floor().offset(5, 2, 0)).isAir();
            end(helper, arena, player, broken && player.getHealth() == 8, "quebrou " + broken + ", vida " + player.getHealth());
        });
    }

    /** A regra é do mundo inteiro, então ela só muda durante o tick do chefe. */
    @GameTest(maxTicks = 100)
    public void caixaSemQuebrar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 99);
        var player = arena.player(helper, 6, 0);
        var boss = boss(arena, -8);
        arena.level().setBlock(arena.floor().offset(6, 3, 0), Blocks.COBBLESTONE.defaultBlockState(), 2);
        dive(helper, arena, player, boss, now -> {
            if (now < 1) return;
            var rules = arena.level().getGameRules();
            rules.set(GameRules.MOB_GRIEFING, false, arena.level().getServer());
            for (int i = 0; i < 60; i++) boss.tick();
            rules.set(GameRules.MOB_GRIEFING, true, arena.level().getServer());
            boolean whole = arena.level().getBlockState(arena.floor().offset(6, 3, 0)).is(Blocks.COBBLESTONE);
            arena.level().removeBlock(arena.floor().offset(6, 3, 0), false);
            end(helper, arena, player, whole && player.getHealth() == 8, "inteiro " + whole + ", vida " + player.getHealth());
        });
    }

    /** Ficar na borda não é abrigo: o golpe chega, e o chefe volta para pairar sobre o piso. */
    @GameTest(maxTicks = 200)
    public void paradoNaBeira(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 152);
        var player = arena.player(helper, 19, 0);
        var boss = boss(arena, -2);
        dive(helper, arena, player, boss, now -> {
            if (now == 80) end(helper, arena, player, player.getHealth() == 8 && !boss.isOpen(), "vida " + player.getHealth() + ", aberto " + boss.isOpen());
        });
    }

    @GameTest(maxTicks = 200)
    public void desvioNaBeira(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 153);
        var player = arena.player(helper, 19, 0);
        var boss = boss(arena, -2);
        boolean[] open = {false};
        dive(helper, arena, player, boss, now -> {
            if (now == 10) player.setPos(arena.at(19, 1, 3));
            open[0] |= boss.isOpen();
            if (now == 80) end(helper, arena, player, player.getHealth() == 20 && open[0] && WeaverArena.distance(arena.floor(), boss.position()) < 16.01, "vida " + player.getHealth() + ", abriu " + open[0] + ", em " + boss.position());
        });
    }

    @GameTest(maxTicks = 100)
    public void beira(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 100);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            Vec3 from = arena.at(0, 8, 0), below = Dive.end(arena.level(), from, arena.at(40, -5, 0), arena.floor()), sky = Dive.end(arena.level(), from, arena.at(35, 60, 35), arena.floor());
            double floor = arena.at(0, 1, 0).y;
            arena.close();
            for (Vec3 end : new Vec3[] {below, sky}) helper.assertTrue(WeaverArena.distance(arena.floor(), end) <= 28.001 && end.y >= floor + 1.5 && end.y <= floor + 22, "termina em " + end);
            helper.succeed();
        });
    }
}
