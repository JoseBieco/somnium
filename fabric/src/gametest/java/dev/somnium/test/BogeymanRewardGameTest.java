package dev.somnium.test;

import java.util.List;
import java.util.Set;

import dev.somnium.block.NightLightBlock;
import dev.somnium.boss.bogeyman.ThrownHanger;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BogeymanRewardGameTest {
    private static int count(ServerPlayer player, Item item) { return player.getInventory().countItem(item); }

    /** Cada um tira do baú o que é seu, uma vez só, mesmo com o servidor reiniciado no meio. */
    @GameTest(maxTicks = 300)
    public void premioDeCadaUm(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 422);
        var first = arena.player(helper, 9, -7);
        var second = arena.player(helper, 5, 5);
        int[] xp = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) BogeymanGameTest.wind(arena, first);
            if (now == 10) {
                var chest = BogeymanGameTest.box(arena).hideouts().getFirst();
                first.interactOn(chest, InteractionHand.MAIN_HAND, Vec3.ZERO);
                helper.assertTrue(count(first, SomniumItems.BOGEYMAN_HANGER) == 0, "prêmio antes da vitória");
                BogeymanGameTest.box(arena).boss().kill(arena.level());
            }
            if (now == 12) xp[0] = arena.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(arena.floor()).inflate(30)).stream().mapToInt(ExperienceOrb::getValue).sum() + first.totalExperience + second.totalExperience;
            if (now == 90) {
                first.interactOn(BogeymanGameTest.box(arena).hideouts().getFirst(), InteractionHand.MAIN_HAND, Vec3.ZERO);
                first.interactOn(BogeymanGameTest.box(arena).hideouts().getFirst(), InteractionHand.MAIN_HAND, Vec3.ZERO);
                BogeymanGameTest.reload(arena, saved -> {});
            }
            if (now != 100) return;
            var chest = BogeymanGameTest.box(arena).hideouts().getFirst();
            first.interactOn(chest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            second.interactOn(chest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            StringBuilder got = new StringBuilder();
            boolean right = true;
            for (ServerPlayer player : List.of(first, second)) {
                int ingots = count(player, net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.somnium.Somnium.id("umbrite_ingot"))), essence = count(player, SomniumItems.WAKEFULNESS_ESSENCE);
                got.append(count(player, SomniumItems.BOGEYMAN_HANGER)).append(count(player, SomniumBlocks.NIGHT_LIGHT.asItem())).append(count(player, SomniumBlocks.BOGEYMAN_HOOD.asItem())).append(count(player, SomniumBlocks.BOGEYMAN_PLUSH.asItem())).append(' ');
                right &= ingots >= 4 && ingots <= 8 && essence >= 2 && essence <= 3;
            }
            BogeymanGameTest.close(arena, first, second);
            helper.assertTrue(got.toString().equals("1111 1111 ") && right && xp[0] >= 1000 && xp[0] <= 1100, "ganharam " + got + ", quantias certas " + right + ", XP " + xp[0]);
            helper.succeed();
        });
    }

    private static List<ItemEntity> dropped(NightmareArena arena) { return arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(40), item -> item.getItem().is(SomniumItems.BOGEYMAN_HANGER)); }

    private static ServerPlayer thrower(GameTestHelper helper, NightmareArena arena) {
        var player = arena.player(helper, 0, 0);
        player.getInventory().setSelectedSlot(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.BOGEYMAN_HANGER));
        player.setYRot(0);
        player.setXRot(0);
        return player;
    }

    private static void fling(ServerPlayer player) { player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND); }

    /** Fere na ida e na volta, volta para a mão e gasta um uso. */
    @GameTest(maxTicks = 200)
    public void cabideVaiEVolta(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 423);
        var player = thrower(helper, arena);
        LivingEntity[] pig = {null};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                pig[0] = arena.spawn(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, 0, 1, 6);
                ((net.minecraft.world.entity.Mob) pig[0]).setNoAi(true);
                fling(player);
                helper.assertTrue(player.getMainHandItem().isEmpty(), "continuou na mão");
            }
            if (now != 60) return;
            float hurt = pig[0].getMaxHealth() - pig[0].getHealth();
            ItemStack back = player.getInventory().getItem(2);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(hurt == 14 && back.is(SomniumItems.BOGEYMAN_HANGER) && back.getDamageValue() == 1, "feriu " + hurt + ", na mão " + back + " com " + back.getDamageValue());
            helper.succeed();
        });
    }

    /** O dono foi embora com o cabide no ar: volta para ele em qualquer dimensão; se saiu do jogo, cai no chão. */
    private static void away(GameTestHelper helper, int slot, boolean leaves) {
        var arena = NightmareArena.open(helper, slot);
        var player = thrower(helper, arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) fling(player);
            if (now == 10 && leaves) TestPlayers.leave(player);
            if (now == 10 && !leaves) player.teleportTo(helper.getLevel(), 1, 100, 1, Set.of(), 0, 0, true);
            if (now != 20) return;
            int items = dropped(arena).size(), flying = arena.level().getEntitiesOfClass(ThrownHanger.class, new AABB(arena.floor()).inflate(40)).size();
            boolean back = !leaves && player.getInventory().getItem(2).is(SomniumItems.BOGEYMAN_HANGER);
            if (!leaves) TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(items == (leaves ? 1 : 0) && flying == 0 && back != leaves, items + " no chão, " + flying + " no ar, com o dono " + back);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void cabideSegueODono(GameTestHelper helper) { away(helper, 424, false); }

    @GameTest(maxTicks = 200)
    public void cabideDeQuemSaiuCai(GameTestHelper helper) { away(helper, 426, true); }

    /** No vazio, onde uma entidade comum some. */
    @GameTest(maxTicks = 200)
    public void cabideVoltaDoVazio(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 427);
        var player = thrower(helper, arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) fling(player);
            if (now == 7) arena.level().getEntitiesOfClass(ThrownHanger.class, new AABB(arena.floor()).inflate(40)).forEach(hanger -> hanger.setPos(hanger.getX(), arena.level().getMinY() - 70, hanger.getZ()));
            if (now != 12) return;
            boolean back = player.getInventory().getItem(2).is(SomniumItems.BOGEYMAN_HANGER);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(back, "sumiu no vazio");
            helper.succeed();
        });
    }

    /** Na volta não fere a montaria, nem quem o dono não vê. */
    @GameTest(maxTicks = 200)
    public void cabideVoltaSemFerirQuemNaoDeve(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 428);
        var player = thrower(helper, arena);
        LivingEntity[] mobs = {null, null};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                mobs[0] = arena.spawn(net.minecraft.world.entity.EntityTypes.HORSE, 0, 1, 0);
                mobs[1] = arena.spawn(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, 0, 1, -3);
                for (var mob : mobs) ((net.minecraft.world.entity.Mob) mob).setNoAi(true);
                player.startRiding(mobs[0], true, false);
                fling(player);
            }
            if (now == 40) {
                boolean safe = mobs[0].getHealth() == mobs[0].getMaxHealth() && player.getInventory().getItem(2).is(SomniumItems.BOGEYMAN_HANGER);
                helper.assertTrue(safe, "o cavalo levou " + (mobs[0].getMaxHealth() - mobs[0].getHealth()));
                player.stopRiding();
                mobs[0].discard();
                player.setPos(arena.at(0, 1, 0));
                fling(player);
            }
            if (now == 45) {
                for (int x = -4; x <= 4; x++) for (int y = 1; y <= 6; y++) arena.level().setBlockAndUpdate(arena.floor().offset(x, y, -6), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                player.setPos(arena.at(0, 1, -9));
            }
            if (now != 90) return;
            float hurt = mobs[1].getMaxHealth() - mobs[1].getHealth();
            boolean back = player.getInventory().getItem(2).is(SomniumItems.BOGEYMAN_HANGER);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(hurt == 0 && back, "atrás da parede levou " + hurt + ", voltou " + back);
            helper.succeed();
        });
    }

    /** O Abajur não protege da luta: os Vexes que servem ao Tecelão passam por ele. */
    @GameTest(maxTicks = 100)
    public void vexDoTecelaoIgnoraOAbajur(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 430);
        double[] walked = new double[2];
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) arena.level().setBlockAndUpdate(arena.floor().above(), SomniumBlocks.NIGHT_LIGHT.defaultBlockState());
            if (now != 10) return;
            var boss = WeaverGameTest.boss(arena, 350, 350);
            for (int i = 0; i < 2; i++) {
                var vex = SomniumEntities.DISTORTED_VEX.create(arena.level(), EntitySpawnReason.NATURAL);
                vex.setPos(arena.at(8, 2, 0));
                vex.setNoAi(true);
                if (i == 1) vex.serve(boss);
                double before = vex.getX();
                vex.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(-2, 0, 0));
                walked[i] = before - vex.getX();
            }
            boss.discard();
            arena.close();
            helper.assertTrue(walked[0] < 1 && walked[1] == 2, "solto andou " + walked[0] + ", do Tecelão " + walked[1]);
            helper.succeed();
        });
    }

    /** Aceso, ninguém nasce nem entra a menos de 8 blocos; apagado, tudo volta. Os de estrutura não ligam. */
    @GameTest(maxTicks = 1000)
    public void abajurDeCabeceira(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 425);
        var player = arena.player(helper, 0, 0);
        var lamp = arena.floor().above();
        double[] closest = {99}, after = {99};
        net.minecraft.world.entity.Mob[] mob = {null};
        WeaverGameTest.ticks(helper, now -> {
            var level = arena.level();
            player.setHealth(player.getMaxHealth());
            if (now == 5) {
                // Uma caixa de pedra dá o escuro em que eles nascem, e a pedra em volta esconde a luz do abajur: o que se mede é só o raio.
                for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) for (int y = 1; y <= 6; y++)
                    if (y == 6 || Math.abs(x) == 15 || Math.abs(z) == 15) level.setBlockAndUpdate(arena.floor().offset(x, y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(lamp, SomniumBlocks.NIGHT_LIGHT.defaultBlockState());
                for (var side : net.minecraft.core.Direction.values()) if (side != net.minecraft.core.Direction.DOWN) level.setBlockAndUpdate(lamp.relative(side), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                player.setPos(arena.at(2, 1, 0));
            }
            if (now == 40) {
                var guest = SomniumEntities.CRAWLING_PHANTOM.create(level, EntitySpawnReason.NATURAL);
                guest.setPos(arena.at(5, 1, 0));
                boolean near = guest.checkSpawnRules(level, EntitySpawnReason.NATURAL);
                guest.setPos(arena.at(12, 1, 0));
                boolean far = guest.checkSpawnRules(level, EntitySpawnReason.NATURAL);
                guest.setPos(arena.at(10, 1, 0));
                level.addFreshEntity(guest);
                guest.setTarget(player);
                mob[0] = guest;
                helper.assertTrue(!near && far, "nasce perto " + near + ", longe " + far);
            }
            if (now > 40 && now < 150) {
                mob[0].setTarget(player);
                closest[0] = Math.min(closest[0], mob[0].position().distanceTo(Vec3.atCenterOf(lamp)));
            }
            if (now == 160) {
                var guest = SomniumEntities.CRAWLING_PHANTOM.create(level, EntitySpawnReason.NATURAL);
                guest.setPos(arena.at(5, 1, 0));
                helper.assertTrue(guest.checkSpawnRules(level, EntitySpawnReason.NATURAL), "apagado, ainda impede de nascer");
            }
            if (now == 150) level.setBlockAndUpdate(lamp, SomniumBlocks.NIGHT_LIGHT.defaultBlockState().setValue(NightLightBlock.LIT, false));
            if (now > 150) {
                mob[0].setTarget(player);
                after[0] = Math.min(after[0], mob[0].position().distanceTo(Vec3.atCenterOf(lamp)));
            }
            if (now < 900 && after[0] >= 7) return;
            String company = arena.company(player) + ", fantasma em " + mob[0].position().subtract(Vec3.atLowerCornerOf(arena.floor())) + ", vivo " + mob[0].isAlive();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(closest[0] >= 7.9 && closest[0] < 11 && after[0] < 7, "aceso, chegou a " + closest[0] + "; apagado, a " + after[0] + company);
            helper.succeed();
        });
    }

    /** O dono saiu do jogo com o cabide sobre o vazio: cai de onde foi lançado, e não no nada. */
    @GameTest(maxTicks = 200)
    public void cabideSobreOVazioNaoSePerde(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 641);
        var player = thrower(helper, arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) fling(player);
            if (now == 7) {
                arena.level().getEntitiesOfClass(ThrownHanger.class, new AABB(arena.floor()).inflate(40)).forEach(hanger -> hanger.setPos(hanger.getX() + 30, hanger.getY(), hanger.getZ()));
                TestPlayers.leave(player);
            }
            if (now != 60) return;
            var items = dropped(arena);
            boolean safe = items.size() == 1 && items.getFirst().position().distanceTo(arena.at(0, 1, 0)) < 4;
            String where = items.stream().map(item -> item.position().subtract(arena.at(0, 1, 0)).toString()).toList().toString();
            arena.close();
            helper.assertTrue(safe, "no chão: " + where);
            helper.succeed();
        });
    }

    /** Lançado de quem já estava sobre o vazio, não há chão onde cair: fica no ar, à espera. */
    @GameTest(maxTicks = 200)
    public void cabideLancadoDoVazioFicaNoAr(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 642);
        var player = thrower(helper, arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var over = arena.at(30, 1, 0);
                player.teleportTo(over.x, over.y, over.z);
                fling(player);
            }
            if (now == 7) TestPlayers.leave(player);
            if (now != 100) return;
            var items = dropped(arena);
            String where = items.stream().map(item -> item.position().subtract(arena.at(30, 1, 0)).toString()).toList().toString();
            boolean safe = items.size() == 1 && items.getFirst().position().distanceTo(arena.at(30, 1, 0)) < 4;
            arena.close();
            helper.assertTrue(safe, "no ar: " + where);
            helper.succeed();
        });
    }
}
