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

    /** Dono que morre, sai do jogo ou troca de dimensão: o cabide cai no chão. */
    @GameTest(maxTicks = 200)
    public void cabideNuncaSePerde(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 424);
        var player = thrower(helper, arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) fling(player);
            if (now == 10) player.teleportTo(helper.getLevel(), 1, 100, 1, Set.of(), 0, 0, true);
            if (now != 20) return;
            int items = dropped(arena).size(), flying = arena.level().getEntitiesOfClass(ThrownHanger.class, new AABB(arena.floor()).inflate(40)).size();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(items == 1 && flying == 0, items + " no chão, " + flying + " no ar");
            helper.succeed();
        });
    }

    /** Aceso, ninguém nasce nem entra a menos de 8 blocos; apagado, tudo volta. Os de estrutura não ligam. */
    @GameTest(maxTicks = 400)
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
            if (now != 300) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(closest[0] >= 7.9 && closest[0] < 11 && after[0] < 7, "aceso, chegou a " + closest[0] + "; apagado, a " + after[0]);
            helper.succeed();
        });
    }
}
