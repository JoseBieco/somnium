package dev.somnium.test;

import dev.somnium.travel.SomniumSavedData;
import dev.somnium.journal.Journal;
import java.util.List;
import java.util.UUID;

import dev.somnium.Somnium;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.item.OreGear;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.sound.BellEffects;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.Rewind;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AdvancementGameTest {
    private static final List<String> ALL = List.of("root", "wide_awake", "shortcut", "no_fall", "overworld_peace", "cloud_maestro", "dont_blink", "first_crystal", "spectral_awakening", "back_in_time", "to_the_dial", "wake_nightmare", "broken_illusion", "insomnia_end", "lord_of_time", "first_lunarite", "against_the_current", "truce", "black_sheep", "no_monsters",
        "dear_diary", "last_page", "rude_awakening", "five_more_minutes", "still_dreaming", "counting_sheep", "sweet_dreams", "clear_sight");

    /** O primeiro Cristal rende a conquista e mostra tudo o que se faz com ele. */
    @GameTest
    public void cristalAbreReceitas(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var recipes = List.of("wakefulness_sword_smithing", "wakefulness_pickaxe_smithing", "wakefulness_helmet_smithing", "wakefulness_chestplate_smithing", "wakefulness_leggings_smithing", "wakefulness_boots_smithing", "wakefulness_axe_smithing", "wakefulness_shovel_smithing", "wakefulness_hoe_smithing", "wakefulness_spear_smithing", "cloud_mantle", "astral_clock")
            .stream().map(id -> ResourceKey.create(Registries.RECIPE, Somnium.id(id))).toList();
        boolean before = recipes.stream().anyMatch(player.getRecipeBook()::contains);
        player.getInventory().add(new ItemStack(SomniumItems.WAKEFULNESS_CRYSTAL));
        player.inventoryMenu.broadcastChanges();
        var missing = recipes.stream().filter(key -> !player.getRecipeBook().contains(key)).toList();
        boolean done = player.getAdvancements().getOrStartProgress(holder(player, "first_crystal")).isDone();
        TestPlayers.leave(player);
        helper.assertTrue(!before && missing.isEmpty() && done, "receitas que faltam: " + missing + ", conquista " + done);
        helper.succeed();
    }

    @GameTest
    public void primeiraLunarita(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var recipes = List.of("sword", "pickaxe", "axe", "shovel", "hoe", "spear", "helmet", "chestplate", "leggings", "boots").stream().map(piece -> ResourceKey.create(Registries.RECIPE, Somnium.id("lunarite_" + piece))).toList();
        boolean before = has(player, "first_lunarite") || recipes.stream().anyMatch(player.getRecipeBook()::contains);
        player.getInventory().add(new ItemStack(OreGear.LUNARITE.raw));
        player.inventoryMenu.broadcastChanges();
        var missing = recipes.stream().filter(key -> !player.getRecipeBook().contains(key)).toList();
        boolean done = has(player, "first_lunarite");
        TestPlayers.leave(player);
        helper.assertTrue(!before && missing.isEmpty() && done, "receitas que faltam: " + missing + ", conquista " + done);
        helper.succeed();
    }

    private static boolean wearing(NightmareArena arena, GameTestHelper helper, int pieces) {
        var player = arena.player(helper, 0, 0);
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) player.setItemSlot(slots.get(i), new ItemStack(OreGear.LUNARITE.armor().get(i)));
        for (int i = 0; i < 40; i++) {
            player.tickCount++;
            player.doTick();
            player.tick();
        }
        boolean granted = has(player, "against_the_current");
        TestPlayers.leave(player);
        return granted;
    }

    @GameTest
    public void contraACorrente(GameTestHelper helper) {
        var dream = NightmareArena.openIn(helper, 6, Somnium.DREAM);
        var nightmare = NightmareArena.openIn(helper, 6, Somnium.NIGHTMARE);
        boolean home = wearing(dream, helper, 4), three = wearing(nightmare, helper, 3), four = wearing(nightmare, helper, 4);
        dream.close();
        nightmare.close();
        helper.assertTrue(!home && !three && four, "4 no Sonho " + home + ", 3 no Pesadelo " + three + ", 4 no Pesadelo " + four);
        helper.succeed();
    }

    private static AdvancementHolder holder(ServerPlayer player, String id) { return player.level().getServer().getAdvancements().get(Somnium.id(id)); }

    static boolean has(ServerPlayer player, String id) { return player.getAdvancements().getOrStartProgress(holder(player, id)).isDone(); }

    static void forget(ServerPlayer player, String id) {
        var advancement = holder(player, id);
        advancement.value().criteria().keySet().forEach(name -> player.getAdvancements().revoke(advancement, name));
    }

    @GameTest
    public void todasCarregam(GameTestHelper helper) {
        var advancements = helper.getLevel().getServer().getAdvancements();
        for (String id : ALL) {
            var advancement = advancements.get(Somnium.id(id));
            helper.assertTrue(advancement != null, "não carregou: " + id);
            helper.assertTrue(advancement.value().parent().isPresent() != id.equals("root"), "pai de " + id);
            helper.assertTrue(advancement.value().display().isPresent(), "sem texto: " + id);
        }
        long total = advancements.getAllAdvancements().stream().filter(one -> one.id().getNamespace().equals(Somnium.MOD_ID) && one.value().display().isPresent()).count();
        helper.assertTrue(total == 31, "são " + total + " conquistas");
        helper.assertTrue(advancements.get(Somnium.id("no_monsters")).value().parent().orElseThrow().equals(Somnium.id("root")), "a do Bicho-Papão não sai da raiz");
        helper.succeed();
    }

    @GameTest
    public void queridoDiario(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.getInventory().add(new ItemStack(Items.BOOK));
        player.inventoryMenu.broadcastChanges();
        boolean book = has(player, "dear_diary");
        player.getInventory().add(new ItemStack(SomniumItems.DREAM_JOURNAL));
        player.inventoryMenu.broadcastChanges();
        boolean journal = has(player, "dear_diary");
        TestPlayers.leave(player);
        helper.assertTrue(!book && journal, "com um livro " + book + ", com o Diário " + journal);
        helper.succeed();
    }

    private static void copy(ServerPlayer player, int number) {
        ItemStack page = new ItemStack(SomniumItems.LOOSE_PAGE);
        page.set(SomniumItems.LOOSE_PAGE_NUMBER, number);
        player.setItemInHand(InteractionHand.MAIN_HAND, page);
        page.use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    /** Só com tudo, seja a última coisa uma página solta ou uma do livro; e quem completou antes de haver a conquista a recebe ao entrar. */
    @GameTest
    public void ultimaPagina(GameTestHelper helper) {
        var loose = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var book = TestPlayers.join(helper, new Vec3(1, 2, 1));
        for (ServerPlayer player : List.of(loose, book)) player.getInventory().setItem(5, new ItemStack(SomniumItems.DREAM_JOURNAL));
        for (var page : Journal.PAGES) Journal.study(loose, page);
        for (int i = 1; i <= Journal.LOOSE; i++) copy(book, i);
        for (int i = 1; i < Journal.LOOSE; i++) copy(loose, i);
        for (var page : Journal.PAGES.subList(1, Journal.PAGES.size())) Journal.study(book, page);
        Journal.saw(book, Journal.PAGES.getFirst());
        boolean early = has(loose, "last_page") || has(book, "last_page");
        copy(loose, Journal.LOOSE);
        Journal.study(book, Journal.PAGES.getFirst());
        boolean byLoose = has(loose, "last_page"), byBook = has(book, "last_page");
        forget(book, "last_page");
        book.doTick();
        boolean entering = has(book, "last_page");
        TestPlayers.leave(loose);
        TestPlayers.leave(book);
        helper.assertTrue(!early && byLoose && byBook && entering, "cedo " + early + ", pela solta " + byLoose + ", pelo livro " + byBook + ", ao entrar " + entering);
        helper.succeed();
    }

    @GameTest
    public void vitoriaAntigaSobreODespertador(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        SomniumSavedData.get(helper.getLevel().getServer()).markWakerVictory(id);
        var winner = TestPlayers.join(helper, new Vec3(1, 2, 1), id);
        var other = TestPlayers.join(helper, new Vec3(1, 2, 1));
        winner.doTick();
        other.doTick();
        boolean won = has(winner, "five_more_minutes"), none = has(other, "five_more_minutes") || has(other, "last_page");
        TestPlayers.leave(winner);
        TestPlayers.leave(other);
        helper.assertTrue(won && !none, "quem venceu " + won + ", quem não " + none);
        helper.succeed();
    }

    @GameTest
    public void raizParaQuemJaEstaLa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 140);
        var inside = arena.player(helper, 0, 0);
        var outside = TestPlayers.join(helper, new Vec3(1, 2, 1));
        for (int i = 0; i < 40; i++) for (ServerPlayer player : List.of(inside, outside)) {
            player.tickCount++;
            player.doTick();
            player.tick();
        }
        boolean in = has(inside, "root"), out = has(outside, "root");
        TestPlayers.leave(inside);
        TestPlayers.leave(outside);
        arena.close();
        helper.assertTrue(in && !out, "no Plano " + in + ", fora " + out);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void atalho(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) helper.setBlock(pos, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        var player = TestPlayers.join(helper, new Vec3(2.5, 2, 2.5));
        BlockPos bed = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(bed, SomniumBlocks.NIGHTMARE_BED.defaultBlockState());
        travel(player, bed);
        boolean entered = player.level().dimension() == Somnium.INSOMNIA_PLANE, granted = has(player, "shortcut");
        forget(player, "shortcut");
        BlockPos there = player.blockPosition();
        player.level().setBlock(there, SomniumBlocks.NIGHTMARE_BED.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        var plane = player.level();
        travel(player, there);
        boolean left = player.level() == level, again = has(player, "shortcut");
        plane.removeBlock(there, false);
        TestPlayers.leave(player);
        helper.assertTrue(entered && granted && left && !again, "entrou " + entered + ", ganhou " + granted + ", saiu " + left + ", ganhou ao sair " + again);
        helper.succeed();
    }

    private static void travel(ServerPlayer player, BlockPos bed) {
        DreamTransitions.beginBed(player, bed);
        for (int i = 0; i < DreamTransitions.CROSSING_TICKS; i++) DreamTransitions.tick(player);
    }

    @GameTest
    public void queda(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
        player.hasChangedDimension();
        boolean high = land(helper, player, SomniumBlocks.DENSE_CLOUD, 16), low = land(helper, player, SomniumBlocks.DENSE_CLOUD, 14), stone = land(helper, player, SomniumBlocks.DREAM_STONE, 16);
        TestPlayers.leave(player);
        helper.assertTrue(high && !low && !stone, "16 na nuvem " + high + ", 14 " + low + ", 16 na pedra " + stone);
        helper.succeed();
    }

    private static boolean land(GameTestHelper helper, ServerPlayer player, Block floor, double distance) {
        helper.setBlock(3, 1, 3, floor);
        player.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        player.fallDistance = distance;
        player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(new Vec3(0, 0, 0), true);
        boolean granted = has(player, "no_fall");
        forget(player, "no_fall");
        return granted;
    }

    @GameTest
    public void paz(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        helper.setBlock(3, 2, 4, Blocks.STONE);
        hang(player, helper.absolutePos(new BlockPos(3, 2, 4)));
        helper.assertBlockPresent(SomniumBlocks.DREAM_CATCHER, new BlockPos(3, 2, 3));
        boolean surface = has(player, "overworld_peace");
        forget(player, "overworld_peace");
        TestPlayers.leave(player);
        var arena = NightmareArena.open(helper, 141);
        var dreamer = arena.player(helper, 0, 0);
        BlockPos wall = arena.floor().offset(0, 1, 3);
        arena.level().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        hang(dreamer, wall);
        boolean hung = arena.level().getBlockState(wall.north()).is(SomniumBlocks.DREAM_CATCHER), plane = has(dreamer, "overworld_peace");
        arena.level().removeBlock(wall, false);
        TestPlayers.leave(dreamer);
        arena.close();
        helper.assertTrue(surface && hung && !plane, "na Superfície " + surface + ", no Plano (" + hung + ") " + plane);
        helper.succeed();
    }

    private static void hang(ServerPlayer player, BlockPos wall) {
        ItemStack catcher = new ItemStack(SomniumBlocks.DREAM_CATCHER);
        player.setItemInHand(InteractionHand.MAIN_HAND, catcher);
        player.gameMode.useItemOn(player, player.level(), catcher, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall).add(0, 0, -0.5), Direction.NORTH, wall, false));
    }

    private static void ring(ServerPlayer player) {
        ItemStack bell = new ItemStack(SomniumItems.SPECTRAL_HAND_BELL);
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(bell));
        player.setItemInHand(InteractionHand.MAIN_HAND, bell);
        player.gameMode.useItem(player, player.level(), bell, InteractionHand.MAIN_HAND);
    }

    @GameTest(skyAccess = true)
    public void maestro(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
        ring(player);
        boolean alone = has(player, "cloud_maestro");
        var allay = helper.spawnWithNoFreeWill(SomniumEntities.CLOUD_ALLAY, new BlockPos(3, 4, 3));
        BellEffects.ring(helper.getLevel(), player.position(), BellEffects.Source.BELL);
        ring(player);
        boolean resting = has(player, "cloud_maestro");
        allay.discard();
        helper.spawnWithNoFreeWill(SomniumEntities.CLOUD_ALLAY, new BlockPos(3, 4, 3));
        ring(player);
        boolean granted = has(player, "cloud_maestro");
        helper.getLevel().getEntitiesOfClass(dev.somnium.entity.Updraft.class, player.getBoundingBox().inflate(20)).forEach(e -> e.discard());
        TestPlayers.leave(player);
        helper.assertTrue(!alone && !resting && granted, "sem Allay " + alone + ", em recarga " + resting + ", pronto " + granted);
        helper.succeed();
    }

    @GameTest(maxTicks = 60)
    public void sentinela(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 142);
        var player = arena.player(helper, 0, 0);
        var first = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 5, 1, 0);
        var second = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, -5, 1, 0);
        first.hurtServer(arena.level(), arena.level().damageSources().generic(), 100_000);
        boolean other = has(player, "dont_blink");
        second.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 100_000);
        boolean mine = has(player, "dont_blink"), dead = first.isDeadOrDying() && second.isDeadOrDying();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(dead && !other && mine, "mortas " + dead + ", outro dano " + other + ", jogador " + mine);
        helper.succeed();
    }

    /** Só o Insone conta, e só pela mão do jogador. */
    @GameTest(maxTicks = 60)
    public void ovelhaNegra(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 280);
        var player = arena.player(helper, 0, 0);
        var hit = arena.level().damageSources().playerAttack(player);
        arena.spawn(SomniumEntities.SLEEPLESS_RAM, 5, 1, 0).hurtServer(arena.level(), arena.level().damageSources().generic(), 100_000);
        arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 5).hurtServer(arena.level(), hit, 100_000);
        boolean before = has(player, "black_sheep");
        arena.spawn(SomniumEntities.SLEEPLESS_RAM, -5, 1, 0).hurtServer(arena.level(), hit, 100_000);
        boolean after = has(player, "black_sheep");
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(!before && after, "antes " + before + ", depois " + after);
        helper.succeed();
    }

    @GameTest
    public void forja(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.getInventory().add(new ItemStack(WakefulnessItems.SWORD));
        player.inventoryMenu.broadcastChanges();
        helper.assertFalse(has(player, "spectral_awakening"), "ganhou só por ter a peça");
        for (Item base : WakefulnessGameTest.bases().keySet()) {
            var menu = new SmithingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), player.blockPosition()));
            menu.getSlot(0).set(new ItemStack(SomniumItems.WAKEFULNESS_ESSENCE));
            menu.getSlot(1).set(new ItemStack(base));
            menu.getSlot(2).set(new ItemStack(SomniumItems.WAKEFULNESS_CRYSTAL));
            menu.getSlot(3).onTake(player, menu.getSlot(3).getItem());
            helper.assertTrue(has(player, "spectral_awakening"), "forjar com " + base + " não conta");
            forget(player, "spectral_awakening");
        }
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void pendulo(GameTestHelper helper) {
        boolean six = fall(helper, 6), five = fall(helper, 5);
        var player = PendulumGameTest.ready(helper);
        Rewind.save(player);
        player.setHealth(5);
        PendulumGameTest.die(player, player.damageSources().generic());
        boolean alive = player.isAlive(), blow = has(player, "back_in_time");
        TestPlayers.leave(player);
        helper.assertTrue(!six && five && alive && !blow, "com 6 " + six + ", com 5 " + five + ", golpe " + blow);
        helper.succeed();
    }

    private static boolean fall(GameTestHelper helper, float health) {
        var player = PendulumGameTest.ready(helper);
        Rewind.save(player);
        player.setHealth(health);
        player.setPos(player.getX(), player.level().getMinY() - 3, player.getZ());
        player.doTick();
        helper.assertTrue(player.getY() > player.level().getMinY(), "não voltou do vazio");
        boolean granted = has(player, "back_in_time");
        TestPlayers.leave(player);
        return granted;
    }

    @GameTest
    public void mapa(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.getInventory().setItem(0, new ItemStack(Items.FILLED_MAP));
        player.inventoryMenu.broadcastChanges();
        boolean common = has(player, "to_the_dial");
        ItemStack dial = new ItemStack(Items.FILLED_MAP);
        dial.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.somnium_insomnia_plane.broken_dial"));
        dial.set(DataComponents.CUSTOM_NAME, Component.literal("Meu mapa"));
        player.getInventory().setItem(1, dial);
        player.inventoryMenu.broadcastChanges();
        boolean found = has(player, "to_the_dial");
        TestPlayers.leave(player);
        helper.assertTrue(!common && found, "comum " + common + ", do Observatório " + found);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void altar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 143);
        var payer = arena.player(helper, 3, 0);
        var friend = arena.player(helper, 5, 0);
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var altar = WeaverAltarGameTest.altar(arena);
            WeaverAltarGameTest.touch(arena, friend, ItemStack.EMPTY);
            boolean empty = has(friend, "wake_nightmare");
            WeaverAltarGameTest.touch(arena, payer, WeaverAltarGameTest.hourglass());
            boolean paid = has(payer, "wake_nightmare");
            for (ServerPlayer player : List.of(payer, friend)) player.setPos(arena.at(100, 1, 0));
            for (int i = 0; i <= WeaverAltarBlockEntity.LEAVE_TICKS; i++) altar.tick(arena.level());
            boolean slept = altar.state() == WeaverAltarBlockEntity.State.SLEEPING;
            for (ServerPlayer player : List.of(payer, friend)) player.setPos(arena.at(3, 1, 0));
            WeaverAltarGameTest.touch(arena, friend, ItemStack.EMPTY);
            boolean resumed = altar.state() == WeaverAltarBlockEntity.State.FIGHTING, free = has(friend, "wake_nightmare");
            closeAltar(arena, payer, friend);
            helper.assertTrue(!empty && paid && slept && resumed && !free, "sem Ampulheta " + empty + ", com " + paid + ", dormiu " + slept + ", retomou " + resumed + " e ganhou " + free);
            helper.succeed();
        });
    }

    private static void closeAltar(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    @GameTest(maxTicks = 150)
    public void ilusao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 144);
        var boss = WeaverGameTest.boss(arena, 200, 350);
        var player = arena.player(helper, 17, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 60) {
                ring(player);
                helper.assertFalse(has(player, "broken_illusion"), "ganhou sem clones");
                boss.split();
            }
            if (now != 65) return;
            ring(player);
            boolean granted = has(player, "broken_illusion");
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(granted, "não ganhou ao desfazer");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void vitoria(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 145);
        var starter = arena.player(helper, 3, 0);
        var friend = arena.player(helper, 5, 0);
        var stranger = arena.player(helper, 60, 0);
        UUID id = friend.getUUID();
        WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            stranger.setPos(arena.at(200, 1, 0));
            WeaverAltarGameTest.touch(arena, starter, WeaverAltarGameTest.hourglass());
            WeaverAltarGameTest.altar(arena).tick(arena.level());
            TestPlayers.leave(friend);
            WeaverAltarGameTest.altar(arena).boss().kill(arena.level());
            boolean won = has(starter, "insomnia_end"), away = has(stranger, "insomnia_end");
            var back = TestPlayers.join(helper, new Vec3(1, 2, 1), id);
            boolean before = has(back, "insomnia_end");
            WeaverAltarGameTest.altar(arena).touch(arena.level(), back, ItemStack.EMPTY);
            boolean after = has(back, "insomnia_end");
            closeAltar(arena, starter, back, stranger);
            helper.assertTrue(won && !away && !before && after, "quem lutou " + won + ", quem não lutou " + away + ", ausente antes " + before + " e depois de buscar " + after);
            helper.succeed();
        });
    }

    @GameTest
    public void senhorDoTempo(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        craft(player, "astral_clock");
        boolean one = has(player, "lord_of_time");
        craft(player, "twilight_wings");
        boolean both = has(player, "lord_of_time");
        TestPlayers.leave(player);
        helper.assertTrue(!one && both, "com um " + one + ", com os dois " + both);
        helper.succeed();
    }

    private static void craft(ServerPlayer player, String recipe) {
        player.triggerRecipeCrafted(player.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Somnium.id(recipe))).orElseThrow(), List.of());
    }
}
