package dev.somnium.test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.JsonOps;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.InsomniaNeedle;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.boss.WeaverClone;
import dev.somnium.entity.DistortedVex;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

public class WeaverRewardGameTest {
    private static String prizes(ServerPlayer player) {
        int[] counts = {player.getInventory().countItem(SomniumItems.WEAVER_SPINDLE), player.getInventory().countItem(SomniumItems.MUSIC_DISC_INSOMNIA), player.getInventory().countItem(SomniumBlocks.WEAVER_HEAD.asItem())};
        return counts[0] + "/" + counts[1] + "/" + counts[2];
    }

    private static void win(NightmareArena arena, ServerPlayer starter) {
        WeaverAltarGameTest.touch(arena, starter, WeaverAltarGameTest.hourglass());
        WeaverAltarGameTest.altar(arena).tick(arena.level());
        WeaverAltarGameTest.altar(arena).boss().kill(arena.level());
    }

    private static int dropped(NightmareArena arena, Item item) {
        return WeaverPhaseTwoGameTest.all(arena, ItemEntity.class).stream().filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    @GameTest(maxTicks = 100)
    public void participantes(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 130);
        var players = new ServerPlayer[] {arena.player(helper, 3, 0), arena.player(helper, 5, 0), arena.player(helper, 7, 0), arena.player(helper, 9, 0)};
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 4) players[3].setPos(arena.at(60, 1, 0));
            if (now == 5) {
                win(arena, players[0]);
                WeaverAltarGameTest.reload(arena); // o servidor reiniciou antes de alguém buscar
                for (ServerPlayer player : players) player.setPos(arena.at(3, 1, 0));
                for (int round = 0; round < 2; round++) for (ServerPlayer player : players) WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
            }
            if (now != 8) return;
            String got = prizes(players[0]) + " " + prizes(players[1]) + " " + prizes(players[2]) + " " + prizes(players[3]);
            int membranes = dropped(arena, SomniumItems.STELLAR_MEMBRANE), crystals = dropped(arena, SomniumItems.WAKEFULNESS_CRYSTAL), loose = dropped(arena, SomniumItems.WEAVER_SPINDLE);
            int experience = WeaverPhaseTwoGameTest.all(arena, ExperienceOrb.class).stream().mapToInt(ExperienceOrb::getValue).sum();
            close(arena, players);
            helper.assertTrue(got.equals("1/1/1 1/1/1 1/1/1 0/0/0"), got);
            helper.assertTrue(membranes >= 4 && membranes <= 8 && crystals >= 2 && crystals <= 4 && loose == 0, membranes + " membranas, " + crystals + " cristais, " + loose + " fusos no chão");
            helper.assertTrue(experience > 0 && experience <= 1500, "experiência no chão " + experience);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void morreuLongeEMochilaCheia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 131);
        var starter = arena.player(helper, 3, 0);
        var archer = arena.player(helper, 5, 0);
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            WeaverAltarGameTest.touch(arena, starter, WeaverAltarGameTest.hourglass());
            var boss = WeaverAltarGameTest.bosses(arena).getFirst();
            boss.hurtServer(level, level.damageSources().playerAttack(archer), 5);
            archer.setPos(arena.at(200, 1, 0));
            WeaverAltarGameTest.altar(arena).tick(level);
            boss.kill(level);
            archer.setPos(arena.at(5, 1, 0));
            for (int i = 0; i < 36; i++) archer.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            var altar = WeaverAltarGameTest.altar(arena);
            altar.touch(level, archer, ItemStack.EMPTY);
            var near = level.getEntitiesOfClass(ItemEntity.class, archer.getBoundingBox().inflate(2));
            boolean fell = near.stream().anyMatch(e -> e.getItem().is(SomniumItems.WEAVER_SPINDLE)) && near.stream().anyMatch(e -> e.getItem().is(SomniumItems.MUSIC_DISC_INSOMNIA));
            close(arena, starter, archer);
            helper.assertTrue(fell, "não caiu aos pés: " + near);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void duasVitoriasEBuscaAntes(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 132);
        var winner = arena.player(helper, 3, 0);
        var friend = arena.player(helper, 5, 0);
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            win(arena, winner);
            helper.assertTrue(WeaverAltarGameTest.altar(arena).state() == WeaverAltarBlockEntity.State.REFORMING, "não morreu");
            WeaverAltarGameTest.touch(arena, winner, ItemStack.EMPTY); // busca só a dele
            for (int i = 0; i < WeaverAltarBlockEntity.REFORM_TICKS; i++) WeaverAltarGameTest.altar(arena).tick(arena.level());
            win(arena, winner);
            var stack = WeaverAltarGameTest.hourglass();
            WeaverAltarGameTest.touch(arena, friend, stack);
            int spindles = friend.getInventory().countItem(SomniumItems.WEAVER_SPINDLE), left = stack.getCount();
            close(arena, winner, friend);
            helper.assertTrue(spindles == 2 && left == 1, spindles + " fusos, Ampulheta " + left);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void chances(GameTestHelper helper) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(WeaverAltarBlockEntity.NEXT_VICTORY);
        int discs = 0, heads = 0, spindles = 0, rolls = 40_000;
        for (int i = 0; i < rolls; i++) for (ItemStack stack : table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY))) {
            if (stack.is(SomniumItems.WEAVER_SPINDLE)) spindles++;
            if (stack.is(SomniumItems.MUSIC_DISC_INSOMNIA)) discs++;
            if (stack.is(SomniumBlocks.WEAVER_HEAD.asItem())) heads++;
        }
        helper.assertTrue(spindles == rolls && Math.abs(discs * 100.0 / rolls - 15) < 1 && Math.abs(heads * 100.0 / rolls - 25) < 1, spindles + " fusos, " + discs + " discos, " + heads + " cabeças");
        helper.succeed();
    }

    /** O que cai no chão, com e sem Saque III, em 300 mortes. */
    @GameTest(maxTicks = 100)
    public void livres(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 133);
        var player = arena.player(helper, 3, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            var boss = WeaverGameTest.boss(arena, 350, 350);
            var sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 3);
            int books = 0, lucid = 0;
            StringBuilder ranges = new StringBuilder();
            for (int looting = 0; looting < 2; looting++) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, looting == 1 ? sword : ItemStack.EMPTY);
                int[] range = {99, 0, 99, 0};
                for (int i = 0; i < 300; i++) {
                    int[] count = new int[2];
                    java.util.function.Consumer<ItemStack> take = stack -> {
                        if (stack.is(SomniumItems.STELLAR_MEMBRANE)) count[0] += stack.getCount();
                        if (stack.is(SomniumItems.WAKEFULNESS_CRYSTAL)) count[1] += stack.getCount();
                    };
                    List<ItemStack> all = new java.util.ArrayList<>();
                    boss.dropFromLootTable(level, level.damageSources().playerAttack(player), true, boss.getLootTable().orElseThrow(), all::add);
                    all.forEach(take);
                    for (ItemStack stack : all) if (stack.is(Items.ENCHANTED_BOOK)) {
                        books++;
                        var enchantments = stack.get(DataComponents.STORED_ENCHANTMENTS);
                        var only = enchantments.entrySet().iterator().next();
                        helper.assertTrue(only.getIntValue() == 2, "livro de nível " + only.getIntValue());
                        if (only.getKey().is(dev.somnium.Somnium.id("lucidity"))) lucid++;
                    }
                    for (int k = 0; k < 2; k++) {
                        range[k * 2] = Math.min(range[k * 2], count[k]);
                        range[k * 2 + 1] = Math.max(range[k * 2 + 1], count[k]);
                    }
                }
                ranges.append(java.util.Arrays.toString(range));
            }
            close(arena, player);
            helper.assertTrue(ranges.toString().equals("[4, 8, 2, 4][7, 11, 5, 7]"), ranges.toString());
            helper.assertTrue(books > 240 && books < 360 && lucid > books * 0.35 && lucid < books * 0.65, books + " livros em 600, " + lucid + " de Lucidez");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void experiencia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 134);
        var player = arena.player(helper, 3, 0);
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            WeaverAltarGameTest.touch(arena, player, WeaverAltarGameTest.hourglass());
            WeaverAltarGameTest.altar(arena).tick(level);
            var boss = WeaverAltarGameTest.bosses(arena).getFirst();
            int first = boss.getExperienceReward(level, null);
            SomniumSavedData.get(level.getServer()).markVictory(player.getUUID());
            int next = boss.getExperienceReward(level, null);
            close(arena, player);
            helper.assertTrue(first == 1500 && next == 450, first + " e " + next);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void semRestos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 135);
        var player = arena.player(helper, 3, 0);
        var boss = WeaverGameTest.boss(arena, 200, 350);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 10) boss.begin(Attack.CALL);
            if (now == 40) boss.split();
            if (now == 41) TemporalWeb.weave(arena.level(), boss, player.position());
            if (now == 42) InsomniaNeedle.fan(boss, arena.at(0, 60, 0), false);
            if (now == 43) boss.thicken(List.of(player.position()));
            if (now == 44) boss.kill(arena.level());
            if (now < 144) return;
            int left = 0;
            for (Class<? extends net.minecraft.world.entity.Entity> type : List.of(WeaverClone.class, DistortedVex.class, TemporalWeb.class, InsomniaNeedle.class, dev.somnium.boss.NightmareWeaver.class)) left += WeaverPhaseTwoGameTest.all(arena, type).size();
            double factor = dev.somnium.time.TimeZones.factorOf(player);
            close(arena, player);
            helper.assertTrue(left == 0 && factor == 1, "sobraram " + left);
            helper.succeed();
        });
    }

    @GameTest
    public void dadosDaVersaoAnterior(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        var old = com.google.gson.JsonParser.parseString("{\"last_beds\":{\"" + player + "\":[1,2,3]},\"clearing_placed\":true}");
        var data = SomniumSavedData.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        boolean first = data.markVictory(player), again = data.markVictory(player);
        var back = SomniumSavedData.CODEC.parse(JsonOps.INSTANCE, SomniumSavedData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(first && !again && data.lastBed(player).isPresent() && data.isClearingPlaced() && back.hasBeatenWeaver(player), "vitória " + first + ", " + again);
        helper.succeed();
    }
}
