package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import dev.somnium.Somnium;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** 40.000 sorteios por tabela, com semente fixa: uma chance de 50% oscila 0,25 ponto, bem dentro do ponto permitido. */
public class ChestLootGameTest {
    private static final int ROLLS = 40_000;

    private record Chests(GameTestHelper helper, String name, List<List<ItemStack>> all) {
        private double share(Predicate<ItemStack> wanted) { return all.stream().filter(chest -> chest.stream().anyMatch(wanted)).count() / (double) ROLLS; }

        Chests chance(double expected, String what, Predicate<ItemStack> wanted) {
            double real = share(wanted);
            helper.assertTrue(Math.abs(real - expected) <= 0.01, name + ": " + what + " em " + real * 100 + "%, e não " + expected * 100 + "%");
            return this;
        }

        /** A quantidade fica sempre na faixa, e os dois extremos acontecem. */
        Chests amount(Item item, int min, int max) {
            int low = Integer.MAX_VALUE, high = 0;
            for (var chest : all) {
                int count = chest.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
                low = Math.min(low, count);
                high = Math.max(high, count);
            }
            helper.assertTrue(low == min && high == max, name + ": " + item + " de " + low + " a " + high);
            return this;
        }

        /** Cada lugar tem a sua página solta, sempre. */
        Chests loose(int number) { return chance(1, "página solta " + number, stack -> stack.is(SomniumItems.LOOSE_PAGE) && Integer.valueOf(number).equals(stack.get(SomniumItems.LOOSE_PAGE_NUMBER))); }

        Chests only(Item... items) {
            var allowed = Set.of(items);
            all.forEach(chest -> chest.forEach(stack -> helper.assertTrue(allowed.contains(stack.getItem()), name + " tem " + stack)));
            return this;
        }

        /** Todos os níveis de {@code min} a {@code max} saem, e nenhum outro. */
        Chests levels(String enchantment, int min, int max) {
            var seen = new java.util.TreeSet<Integer>();
            all.forEach(chest -> chest.forEach(stack -> { int level = level(stack, enchantment); if (level > 0) seen.add(level); }));
            helper.assertTrue(seen.first() == min && seen.last() == max && seen.size() == max - min + 1, name + ": " + enchantment + " nos níveis " + seen);
            return this;
        }
    }

    private static int level(ItemStack stack, String enchantment) {
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored == null) return 0;
        return stored.entrySet().stream().filter(e -> e.getKey().is(Somnium.id(enchantment))).mapToInt(e -> e.getIntValue()).findFirst().orElse(0);
    }

    private static Chests roll(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/" + name)));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var all = new ArrayList<List<ItemStack>>(ROLLS);
        for (int i = 0; i < ROLLS; i++) all.add(table.getRandomItems(params, 1_000_003L * i + 17).stream().filter(stack -> !stack.isEmpty()).toList());
        return new Chests(helper, name, all);
    }

    @GameTest
    public void gazebo(GameTestHelper helper) {
        roll(helper, "allay_gazebo").loose(3).only(SomniumItems.LOOSE_PAGE, SomniumBlocks.DREAM_WOOL.asItem(), Items.AMETHYST_SHARD, Items.GLOW_BERRIES, Items.CLOCK)
            .amount(SomniumBlocks.DREAM_WOOL.asItem(), 2, 5).amount(Items.AMETHYST_SHARD, 1, 4).amount(Items.GLOW_BERRIES, 3, 6).amount(Items.CLOCK, 0, 1)
            .chance(0.25, "Relógio", stack -> stack.is(Items.CLOCK));
        helper.succeed();
    }

    @GameTest
    public void moinho(GameTestHelper helper) {
        roll(helper, "hanging_windmill").only(Items.POTION, Items.PHANTOM_MEMBRANE, Items.ENCHANTED_BOOK)
            .amount(Items.POTION, 1, 2).amount(Items.PHANTOM_MEMBRANE, 1, 3).levels("cloud_step", 1, 1)
            .chance(1, "Queda Lenta", stack -> stack.is(Items.POTION) && stack.get(DataComponents.POTION_CONTENTS).is(Potions.SLOW_FALLING))
            .chance(0.4, "Passo de Nuvem", stack -> level(stack, "cloud_step") > 0);
        helper.succeed();
    }

    @GameTest
    public void cripta(GameTestHelper helper) {
        roll(helper, "paralysis_crypt").only(SomniumItems.WAKEFULNESS_CRYSTAL, SomniumItems.WAKEFULNESS_ESSENCE, Items.ENCHANTED_BOOK)
            .amount(SomniumItems.WAKEFULNESS_CRYSTAL, 1, 3).amount(SomniumItems.WAKEFULNESS_ESSENCE, 0, 1).levels("lucidity", 1, 1).levels("awakening", 1, 3)
            .chance(0.5, "Essência", stack -> stack.is(SomniumItems.WAKEFULNESS_ESSENCE)).chance(0.25, "livro", stack -> stack.is(Items.ENCHANTED_BOOK));
        helper.succeed();
    }

    @GameTest
    public void torre(GameTestHelper helper) {
        roll(helper, "inverted_tower_floor").only(SomniumItems.SPECTRAL_GEAR, SomniumItems.STELLAR_MEMBRANE, Items.ENCHANTED_BOOK)
            .amount(SomniumItems.SPECTRAL_GEAR, 1, 2).amount(SomniumItems.STELLAR_MEMBRANE, 0, 2).levels("temporal_anchor", 1, 2)
            .chance(0.2, "Âncora", stack -> level(stack, "temporal_anchor") > 0);
        roll(helper, "inverted_tower_final").loose(7).only(SomniumItems.LOOSE_PAGE, SomniumItems.DREAM_HOURGLASS, Items.ENCHANTED_BOOK).levels("temporal_anchor", 1, 3)
            .chance(0.5, "Ampulheta", stack -> stack.is(SomniumItems.DREAM_HOURGLASS)).chance(1, "Âncora", stack -> level(stack, "temporal_anchor") > 0);
        helper.succeed();
    }

    @GameTest
    public void pequenasDaUmPontoUm(GameTestHelper helper) {
        Item lunarite = OreGear.LUNARITE.raw, umbrite = OreGear.UMBRITE.raw, wool = SomniumBlocks.DREAM_WOOL.asItem(), sand = SomniumBlocks.TIME_SAND.asItem();
        roll(helper, "forgotten_bed").only(Items.PAPER, lunarite, Items.COBWEB, Items.CLOCK, SomniumItems.DREAM_JOURNAL).amount(lunarite, 1, 3).amount(Items.COBWEB, 1, 2).amount(Items.PAPER, 1, 1)
            .chance(1, "bilhete", stack -> stack.is(Items.PAPER) && stack.get(DataComponents.LORE).lines().size() == 2 && stack.has(DataComponents.ITEM_NAME))
            .chance(0.2, "Relógio", stack -> stack.is(Items.CLOCK)).chance(0.35, "Diário", stack -> stack.is(SomniumItems.DREAM_JOURNAL));
        roll(helper, "empty_pen").loose(4).only(SomniumItems.LOOSE_PAGE, wool, Items.SHEARS, lunarite).amount(wool, 2, 5).amount(lunarite, 1, 2)
            .chance(1, "tesoura gasta", stack -> stack.is(Items.SHEARS) && stack.getDamageValue() >= stack.getMaxDamage() * 0.39 && stack.getDamageValue() <= stack.getMaxDamage() * 0.81);
        roll(helper, "statue_circle").only(umbrite, SomniumItems.WAKEFULNESS_ESSENCE, Items.ENCHANTED_BOOK).amount(umbrite, 1, 3).amount(SomniumItems.WAKEFULNESS_ESSENCE, 1, 1)
            .levels("awakening", 1, 2).chance(0.25, "Despertar", stack -> level(stack, "awakening") > 0);
        roll(helper, "fallen_hand").only(umbrite, sand).amount(umbrite, 1, 3).amount(sand, 1, 3);
        helper.succeed();
    }

    @GameTest
    public void mediasDaUmPontoUm(GameTestHelper helper) {
        Item lunarite = OreGear.LUNARITE.ingot, umbrite = OreGear.UMBRITE.ingot, wool = SomniumBlocks.DREAM_WOOL.asItem();
        roll(helper, "cloud_nursery").only(wool, lunarite, Items.ENCHANTED_BOOK).amount(wool, 2, 4).amount(lunarite, 1, 3).levels("cloud_step", 1, 1)
            .chance(0.3, "Passo de Nuvem", stack -> level(stack, "cloud_step") > 0);
        roll(helper, "lavender_maze").loose(2).only(SomniumItems.LOOSE_PAGE, lunarite, Items.POTION, Items.ENCHANTED_BOOK).amount(lunarite, 2, 4).amount(Items.POTION, 1, 1).levels("lucidity", 1, 1)
            .chance(1, "Queda Lenta", stack -> stack.is(Items.POTION) && stack.get(DataComponents.POTION_CONTENTS).is(Potions.SLOW_FALLING)).chance(0.4, "Lucidez", stack -> level(stack, "lucidity") > 0);
        roll(helper, "locked_room").loose(5).only(SomniumItems.LOOSE_PAGE, umbrite, SomniumItems.WAKEFULNESS_CRYSTAL, Items.ENCHANTED_BOOK).amount(umbrite, 2, 4).amount(SomniumItems.WAKEFULNESS_CRYSTAL, 1, 2).levels("lucidity", 1, 2)
            .chance(0.3, "Lucidez", stack -> level(stack, "lucidity") > 0);
        roll(helper, "watchmaker_workshop").loose(1).only(SomniumItems.LOOSE_PAGE, SomniumItems.SPECTRAL_GEAR, umbrite, SomniumItems.STELLAR_MEMBRANE, Items.ENCHANTED_BOOK).amount(SomniumItems.SPECTRAL_GEAR, 1, 3).amount(umbrite, 1, 3)
            .amount(SomniumItems.STELLAR_MEMBRANE, 1, 2).levels("temporal_anchor", 1, 1).chance(0.3, "Âncora", stack -> level(stack, "temporal_anchor") > 0);
        helper.succeed();
    }

    @GameTest
    public void alvorada(GameTestHelper helper) {
        Item lunarite = OreGear.LUNARITE.ingot, brass = SomniumBlocks.BRASS_BLOCK.asItem(), lamp = SomniumBlocks.BRASS_LAMP.asItem(), lavender = SomniumBlocks.SPECTRAL_LAVENDER.asItem();
        roll(helper, "dawn_tower_common").only(brass, lavender, Items.HONEY_BOTTLE, Items.BREAD, Items.CLOCK, lunarite).amount(brass, 2, 5).amount(Items.BREAD, 2, 4).chance(0.5, "Relógio", stack -> stack.is(Items.CLOCK));
        roll(helper, "dawn_tower_rare").loose(6).only(SomniumItems.LOOSE_PAGE, lunarite, SomniumItems.SPECTRAL_GEAR, lamp, SomniumItems.STELLAR_MEMBRANE, Items.ENCHANTED_BOOK).amount(lunarite, 2, 5).amount(SomniumItems.SPECTRAL_GEAR, 1, 2).levels("cloud_step", 1, 1)
            .chance(0.35, "Passo de Nuvem", stack -> level(stack, "cloud_step") > 0);
        helper.succeed();
    }

    @GameTest
    public void casarao(GameTestHelper helper) {
        Item umbrite = OreGear.UMBRITE.raw, lunarite = OreGear.LUNARITE.raw, wool = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("white_wool"));
        helper.assertTrue(wool != Items.AIR, "lã branca não existe");
        roll(helper, "manor_common").only(Items.BREAD, Items.CANDLE, Items.STRING, Items.PAPER, lunarite).amount(lunarite, 1, 3);
        roll(helper, "manor_library").loose(8).only(SomniumItems.LOOSE_PAGE, Items.BOOK, Items.PAPER, Items.ENCHANTED_BOOK, Items.EXPERIENCE_BOTTLE).amount(Items.PAPER, 2, 6).levels("lucidity", 1, 2).chance(0.4, "Lucidez", stack -> level(stack, "lucidity") > 0)
            .chance(0.5, "frasco", stack -> stack.is(Items.EXPERIENCE_BOTTLE));
        roll(helper, "manor_wardrobe").only(Items.LEATHER, wool, Items.LEATHER_BOOTS, SomniumBlocks.PATCHWORK.asItem(), umbrite).amount(umbrite, 0, 2).chance(0.35, "Umbrita", stack -> stack.is(umbrite));
        roll(helper, "manor_attic").only(OreGear.UMBRITE.ingot, SomniumItems.WAKEFULNESS_CRYSTAL, SomniumBlocks.LETTER_BLOCK.asItem(), Items.ENCHANTED_BOOK, SomniumItems.MUSIC_DISC_INSOMNIA).amount(OreGear.UMBRITE.ingot, 2, 4)
            .levels("lucidity", 1, 2).chance(0.5, "Lucidez", stack -> level(stack, "lucidity") > 0).chance(0.2, "disco", stack -> stack.is(SomniumItems.MUSIC_DISC_INSOMNIA));
        helper.succeed();
    }

    /** O mapa fica de fora: aqui não há arena para achar, e o StructureClientTest o prova num mundo de verdade. */
    @GameTest
    public void observatorio(GameTestHelper helper) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/forgotten_observatory")));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var counts = new java.util.TreeSet<Integer>();
        for (int i = 0; i < 200; i++) {
            // Pilha vazia não ocupa lugar no baú.
            var items = table.getRandomItems(params, i * 7_919L).stream().filter(stack -> !stack.isEmpty()).toList();
            helper.assertTrue(items.size() == 1 && items.getFirst().is(Items.BOOK), "sem arena, o baú devia ter só livros: " + items);
            counts.add(items.getFirst().getCount());
        }
        helper.assertTrue(counts.equals(Set.of(1, 2, 3)), "livros: " + counts);
        helper.succeed();
    }
}
