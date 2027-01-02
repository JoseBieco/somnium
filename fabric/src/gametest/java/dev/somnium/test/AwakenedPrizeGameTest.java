package dev.somnium.test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.entity.SleepingStatue;
import dev.somnium.entity.SleepingStatue.Who;
import dev.somnium.journal.Journal;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.Clearing;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AwakenedPrizeGameTest {
    private static int count(ServerPlayer player, Item item) { return player.getInventory().countItem(item); }

    /** Vence o que estiver no altar. @return a experiência que ele daria */
    private static int win(NightmareArena arena, WeaverAltarBlockEntity altar, ServerPlayer player) {
        NightmareWeaver boss = altar.boss();
        int xp = boss.getExperienceReward(arena.level(), player);
        boss.kill(arena.level());
        return xp;
    }

    private static void clear(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(40)).forEach(ItemEntity::discard);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    /** A primeira: molde, cabeça e disco garantidos, os itens comuns em dobro, 2.500 de experiência, a página, a conquista e o texto do fim, linha a linha. Depois, 700. */
    @GameTest(maxTicks = 560)
    public void primeiraVitoria(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 976);
        var player = arena.player(helper, 3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        var got = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                AwakenedWeaverGameTest.beat(player, 0);
                player.setShiftKeyDown(true);
                WeaverAltarGameTest.touch(arena, player, WeaverAltarGameTest.hourglass());
                player.setShiftKeyDown(false);
            }
            if (now == 7) {
                got.append(win(arena, altar, player));
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                got.append(" ").append(AdvancementGameTest.has(player, "wide_awake")).append(" ").append(JournalGameTest.boss(player, "awakened_weaver")).append(" ").append(JournalGameTest.boss(player, "nightmare_weaver"));
            }
            if (now == 40) got.append(" | cedo ").append(ending(player));
            if (now < 520) return;
            WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
            got.append(", fim ").append(ending(player)).append(" | ").append(count(player, SomniumItems.HOUR_THREAD_TEMPLATE)).append(count(player, SomniumBlocks.AWAKENED_WEAVER_HEAD.asItem())).append(count(player, SomniumItems.MUSIC_DISC_VIGIL)).append(count(player, SomniumItems.WEAVER_SPINDLE));
            clear(arena, player);
            helper.assertTrue(got.toString().equals("2500 true lutou, STUDIED STUDIED | cedo 0, fim 5 | 1112"), got.toString());
            helper.succeed();
        });
    }

    private static long ending(ServerPlayer player) {
        return TestPlayers.heard(player).stream().filter(line -> line.getContents() instanceof TranslatableContents text && text.getKey().startsWith("somnium_insomnia_plane.weaver.end.")).count();
    }

    /** Quem ajudou sem ter vencido os outros leva os prêmios, não a conquista. E quem já o venceu ganha 700 e não ouve o fim outra vez. */
    @GameTest(maxTicks = 200)
    public void amigoEVeterano(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 977);
        var veteran = arena.player(helper, 3, 0);
        var friend = arena.player(helper, -3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        var got = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                AwakenedWeaverGameTest.beat(veteran, 0);
                SomniumSavedData.get(arena.level().getServer()).markAwakenedVictory(veteran.getUUID());
                veteran.setShiftKeyDown(true);
                WeaverAltarGameTest.touch(arena, veteran, WeaverAltarGameTest.hourglass());
                veteran.setShiftKeyDown(false);
            }
            if (now == 7) {
                got.append(win(arena, altar, veteran));
                for (var player : List.of(veteran, friend)) {
                    WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
                    got.append(" ").append(count(player, SomniumItems.MUSIC_DISC_VIGIL)).append(AdvancementGameTest.has(player, "wide_awake"));
                }
            }
            if (now < 180) return;
            got.append(" ").append(ending(veteran)).append(" ").append(ending(friend));
            clear(arena, veteran, friend);
            helper.assertTrue(got.toString().equals("2500 0true 1false 0 2"), got.toString());
            helper.succeed();
        });
    }

    /** Depois da primeira: molde 25%, cabeça 10%, nenhum disco. */
    @GameTest(maxTicks = 60)
    public void chancesDepois(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("gameplay/awakened_weaver_again")));
        int[] seen = new int[3];
        for (int i = 0; i < 4000; i++) for (ItemStack stack : table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY))) {
            if (stack.is(SomniumItems.HOUR_THREAD_TEMPLATE)) seen[0]++;
            if (stack.is(SomniumBlocks.AWAKENED_WEAVER_HEAD.asItem())) seen[1]++;
            if (stack.is(SomniumItems.MUSIC_DISC_VIGIL)) seen[2]++;
        }
        helper.assertTrue(Math.abs(seen[0] - 1000) < 170 && Math.abs(seen[1] - 400) < 120 && seen[2] == 0, seen[0] + " " + seen[1] + " " + seen[2]);
        helper.succeed();
    }

    /** O que cai no chão vem em dobro: de 8 a 16 membranas, contra 4 a 8. E a experiência de quem já o venceu: 700, contra 450. */
    @GameTest(maxTicks = 60)
    public void noChaoEmDobro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 978);
        var player = arena.player(helper, 12, 0);
        int[] total = new int[2];
        for (int i = 0; i < 40; i++) {
            var boss = NightmareWeaver.wake(arena.level(), arena.floor(), 100, 480, i % 2 == 0);
            int xp = boss.getExperienceReward(arena.level(), player);
            helper.assertTrue(xp == (i % 2 == 0 ? 700 : 450), "experiência " + xp);
            boss.kill(arena.level());
            boss.discard();
            for (ItemEntity item : arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(40))) {
                if (item.getItem().is(SomniumItems.STELLAR_MEMBRANE)) total[i % 2] += item.getItem().getCount();
                item.discard();
            }
        }
        clear(arena, player);
        helper.assertTrue(total[1] >= 80 && total[1] <= 160 && total[0] >= 180 && total[0] <= 300, "desperto " + total[0] + ", comum " + total[1]);
        helper.succeed();
    }

    /** Um mundo de antes não tem o campo: abre, e ninguém venceu. E o campo novo vai e volta. */
    @GameTest
    public void mundoAntigo(GameTestHelper helper) {
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        UUID id = UUID.randomUUID();
        var data = SomniumSavedData.CODEC.parse(ops, new CompoundTag()).getOrThrow();
        boolean before = data.hasBeatenAwakened(id), first = data.markAwakenedVictory(id), second = data.markAwakenedVictory(id);
        var back = SomniumSavedData.CODEC.parse(ops, SomniumSavedData.CODEC.encodeStart(ops, data).getOrThrow()).getOrThrow();
        helper.assertTrue(!before && first && !second && back.hasBeatenAwakened(id), before + " " + first + " " + second + " " + back.hasBeatenAwakened(id));
        helper.succeed();
    }

    /** Vencer o Tecelão comum não abre a página do Desperto. */
    @GameTest
    public void duasPaginas(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.awardStat(net.minecraft.stats.Stats.ENTITY_KILLED.get(dev.somnium.registry.SomniumEntities.NIGHTMARE_WEAVER));
        Journal.won(player.level(), Set.of(player.getUUID()), "nightmare_weaver");
        var common = Journal.state(player.getStats(), Journal.page("nightmare_weaver"));
        var awake = Journal.state(player.getStats(), Journal.page(Journal.AWAKENED));
        TestPlayers.leave(player);
        helper.assertTrue(common == Journal.State.STUDIED && awake == Journal.State.UNKNOWN, common + " " + awake);
        helper.succeed();
    }

    private static List<SleepingStatue> statues(ServerLevel level) { return level.getEntitiesOfClass(SleepingStatue.class, new AABB(0, 100, 0, 1, 103, 1).inflate(24)); }

    /** As cinco aparecem quando chega quem venceu, uma de cada, não por cima do que há; e só ele as vê. */
    @GameTest(maxTicks = 200)
    public void estatuas(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        Clearing.ensurePlaced(level);
        var winner = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var other = TestPlayers.join(helper, new Vec3(1, 2, 1));
        for (var player : List.of(winner, other)) player.teleportTo(level, 0.5, 101, 8.5, Set.of(), 0, 0, false);
        BlockPos built = Clearing.statue(Who.SANDMAN);
        var got = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now < 40 || now > 44) return;
            if (now == 40) {
                statues(level).forEach(SleepingStatue::discard);
                level.setBlockAndUpdate(built, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
                tick(other);
                got.append(statues(level).size());
                SomniumSavedData.get(level.getServer()).markAwakenedVictory(winner.getUUID());
                tick(winner);
                got.append(" ").append(statues(level).size());
                level.removeBlock(built, false);
            }
            if (now < 44) return;
            tick(winner);
            tick(winner);
            var all = statues(level);
            got.append(" ").append(all.size()).append(" ").append(all.stream().map(SleepingStatue::who).distinct().count());
            got.append(" ").append(all.stream().allMatch(one -> one.broadcastToPlayer(winner))).append(" ").append(all.stream().anyMatch(one -> one.broadcastToPlayer(other)));
            level.setBlockAndUpdate(built, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
            tick(winner);
            got.append(" ").append(statues(level).size());
            level.removeBlock(built, false);
            tick(winner);
            got.append(" ").append(statues(level).size());
            boolean solid = Stream.of(Who.values()).allMatch(who -> !level.getBlockState(Clearing.statue(who).below()).isAir());
            statues(level).forEach(SleepingStatue::discard);
            TestPlayers.leave(winner);
            TestPlayers.leave(other);
            helper.assertTrue(solid && got.toString().equals("0 4 5 5 true false 4 5"), got + " chão " + solid);
            helper.succeed();
        });
    }

    private static void tick(ServerPlayer player) {
        player.tickCount = 40;
        Clearing.tickStatues(player);
    }

    /** Quem venceu o Desperto com amigos e só depois o último dos outros recebe a conquista ali mesmo. */
    @GameTest
    public void oUltimoQueFaltava(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 979);
        var player = arena.player(helper, 3, 0);
        AwakenedWeaverGameTest.beat(player, 0);
        var data = SomniumSavedData.get(arena.level().getServer());
        data.markAwakenedVictory(player.getUUID());
        arena.level().setBlockAndUpdate(arena.floor().above(), SomniumBlocks.DAWN_HUB.defaultBlockState());
        boolean before = AdvancementGameTest.has(player, "wide_awake");
        ((dev.somnium.boss.BossHost) arena.level().getBlockEntity(arena.floor().above())).reward(arena.level(), player.getUUID());
        boolean after = AdvancementGameTest.has(player, "wide_awake");
        clear(arena, player);
        helper.assertTrue(!before && after, before + " " + after);
        helper.succeed();
    }

    /** Fechar o mundo no meio do que ele diz, ou sair de perto, não perde o resto. */
    @GameTest(maxTicks = 700)
    public void oFimEspera(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 980);
        var player = arena.player(helper, 3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        var got = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                AwakenedWeaverGameTest.beat(player, 0);
                player.setShiftKeyDown(true);
                WeaverAltarGameTest.touch(arena, player, WeaverAltarGameTest.hourglass());
                player.setShiftKeyDown(false);
            }
            if (now == 7) win(arena, altar, player);
            if (now == 100) {
                WeaverAltarGameTest.reload(arena);
                player.teleportTo(arena.level(), arena.floor().getX() + 90, 200, arena.floor().getZ(), Set.of(), 0, 0, false);
                player.setNoGravity(true);
            }
            if (now == 300) {
                got.append(ending(player));
                player.teleportTo(arena.level(), arena.floor().getX() + 3.5, arena.floor().getY() + 1, arena.floor().getZ() + 0.5, Set.of(), 0, 0, false);
            }
            if (now < 680) return;
            got.append(" ").append(ending(player));
            clear(arena, player);
            helper.assertTrue(got.toString().equals("1 5"), got.toString());
            helper.succeed();
        });
    }
}
