package dev.somnium.test;

import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.block.WatchDrawerBlock;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.boss.watchmaker.RoseLayout;
import dev.somnium.item.WatchmakerLens;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import dev.somnium.block.BedsideTableBlock;
import dev.somnium.block.FurnitureBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Os blocos da Catedral Parada e o que o Relojoeiro deixa. */
public class CathedralPrizeGameTest {
    /** Todos se fazem na bancada, não precisam de apoio e soltam a si mesmos. */
    @GameTest
    public void blocosDaCatedral(GameTestHelper helper) {
        ItemStack glass = new ItemStack(Items.GLASS), brass = new ItemStack(SomniumBlocks.BRASS_BLOCK), stone = new ItemStack(SomniumBlocks.POLISHED_INSOMNIA_STONE), plank = new ItemStack(Items.OAK_PLANKS), none = ItemStack.EMPTY;
        var panes = List.of(SomniumBlocks.STILL_GLASS_SUN, SomniumBlocks.STILL_GLASS_MOON, SomniumBlocks.STILL_GLASS_EYE);
        var dyes = List.of("yellow_dye", "light_blue_dye", "pink_dye");
        for (int i = 0; i < 3; i++) WoodGameTest.craft(helper, 3, 3, List.of(glass, new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(dyes.get(i)))), glass, glass, brass, glass, glass, glass, glass), panes.get(i), 7);
        WoodGameTest.craft(helper, 3, 3, List.of(stone, none, stone, none, brass, none, stone, none, stone), SomniumBlocks.CATHEDRAL_TRACERY, 4);
        WoodGameTest.craft(helper, 1, 2, List.of(new ItemStack(SomniumBlocks.TIME_SAND), new ItemStack(Items.CANDLE)), SomniumBlocks.STILL_CANDLE, 1);
        WoodGameTest.craft(helper, 3, 3, List.of(plank, brass, plank, plank, new ItemStack(Items.CLOCK), plank, plank, plank, plank), SomniumBlocks.TICKING_DRAWER, 1);
        var blocks = List.of(SomniumBlocks.STILL_GLASS_SUN, SomniumBlocks.STILL_GLASS_MOON, SomniumBlocks.STILL_GLASS_EYE, SomniumBlocks.CATHEDRAL_TRACERY, SomniumBlocks.STILL_CANDLE, SomniumBlocks.TICKING_DRAWER);
        for (int i = 0; i < blocks.size(); i++) helper.setBlock(new BlockPos(i % 3 * 3, 4, i / 3 * 4), blocks.get(i));
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos pos = new BlockPos(i % 3 * 3, 4, i / 3 * 4);
                helper.assertBlockPresent(blocks.get(i), pos);
                helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
                helper.assertTrue(WoodGameTest.dropped(helper, pos, blocks.get(i)) == 1, blocks.get(i) + " não soltou a si mesmo");
            }
            helper.succeed();
        });
    }

    /** O gaveteiro guarda 27 pilhas, dá sinal ao comparador e devolve tudo ao quebrar. */
    @GameTest
    public void gaveteiro(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SomniumBlocks.TICKING_DRAWER);
        var drawer = (FurnitureBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        int size = drawer.getContainerSize();
        drawer.setItem(size - 1, new ItemStack(SomniumItems.SPECTRAL_GEAR, 5));
        int signal = helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(pos), net.minecraft.core.Direction.UP);
        boolean shut = !helper.getBlockState(pos).getValue(BedsideTableBlock.OPEN);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.assertTrue(size == 27 && signal == 1 && shut, size + " espaços, sinal " + signal);
        helper.assertItemEntityCountIs(SomniumItems.SPECTRAL_GEAR, pos, 2, 5);
        helper.succeed();
    }

    private static BlockPos drawer(NightmareArena arena) {
        BlockPos pos = arena.floor().above().north(RoseLayout.DRAWER);
        if (!arena.level().getBlockState(pos).is(SomniumBlocks.WATCH_DRAWER)) arena.level().setBlockAndUpdate(pos, SomniumBlocks.WATCH_DRAWER.defaultBlockState().setValue(WatchDrawerBlock.FACING, Direction.SOUTH));
        return pos;
    }

    private static boolean isOpen(NightmareArena arena) { return arena.level().getBlockState(drawer(arena)).getValue(WatchDrawerBlock.OPEN); }

    private static String share(ServerPlayer player) {
        var bag = player.getInventory();
        int ingots = bag.countItem(BuiltInRegistries.ITEM.getValue(Somnium.id("umbrite_ingot"))), gears = bag.countItem(SomniumItems.SPECTRAL_GEAR), crystals = bag.countItem(SomniumItems.WAKEFULNESS_CRYSTAL);
        return "" + bag.countItem(SomniumItems.ECHO_WATCH) + bag.countItem(SomniumItems.WATCHMAKER_LENS) + bag.countItem(SomniumBlocks.WATCHMAKER_LOUPES.asItem()) + bag.countItem(SomniumBlocks.WATCHMAKER_PLUSH.asItem())
            + (ingots >= 4 && ingots <= 8 && gears >= 3 && gears <= 5 && crystals >= 1 && crystals <= 2) + " ";
    }

    /** Cada um tira da gaveta a sua parte, uma vez só, mesmo com o mundo recarregado no meio. */
    @GameTest(maxTicks = 200)
    public void premioDeCadaUm(GameTestHelper helper) {
        var arena = WatchmakerGameTest.rose(helper, 811);
        var first = arena.player(helper, 0, 5);
        var second = arena.player(helper, 4, 5);
        var log = new StringBuilder();
        drawer(arena);
        WeaverGameTest.ticks(helper, now -> {
            first.setHealth(20);
            second.setHealth(20);
            WatchmakerGameTest.wake(arena, first, now);
            if (now == 25) {
                SandmanGameTest.use(arena, first, drawer(arena));
                log.append(share(first)).append(isOpen(arena)).append(' ');
                WatchmakerGameTest.boss(arena).setHealth(1);
                WatchmakerGameTest.hit(arena, first, 30);
            }
            if (now == 30) {
                log.append(isOpen(arena)).append(' ');
                SandmanGameTest.use(arena, first, drawer(arena));
                SandmanGameTest.use(arena, first, drawer(arena));
                log.append(share(first));
                var hub = WatchmakerGameTest.hub(arena);
                var state = hub.getBlockState();
                var saved = hub.saveCustomOnly(arena.level().registryAccess());
                hub.boss().discard();
                arena.level().removeBlock(hub.getBlockPos(), false);
                arena.level().setBlockAndUpdate(hub.getBlockPos(), state);
                WatchmakerGameTest.hub(arena).loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), saved));
            }
            if (now == 40) {
                log.append(isOpen(arena)).append(' ');
                SandmanGameTest.use(arena, second, drawer(arena));
                log.append(share(second));
            }
            if (now != 45) return;
            log.append(isOpen(arena)).append(' ').append(AdvancementGameTest.has(first, "end_of_shift")).append(AdvancementGameTest.has(second, "end_of_shift")).append(AdvancementGameTest.has(first, "deja_vu")).append(' ')
                .append(dev.somnium.travel.SomniumSavedData.get(arena.level().getServer()).hasBeatenWatchmaker(first.getUUID())).append(JournalGameTest.boss(first, "blind_watchmaker"));
            WatchmakerGameTest.close(arena, first, second);
            helper.assertTrue(log.toString().equals("0000false false true 1111true true 1111true false truetruefalse true" + "lutou, STUDIED"), log.toString());
            helper.succeed();
        });
    }

    private static Husk husk(NightmareArena arena, double x, double z) {
        var husk = EntityTypes.HUSK.create(arena.level(), EntitySpawnReason.COMMAND);
        husk.setPos(arena.at(x, 1, z));
        husk.setNoAi(true);
        husk.setPersistenceRequired();
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        arena.level().addFreshEntity(husk);
        return husk;
    }

    private static void strike(NightmareArena arena, ServerPlayer player, LivingEntity target, float damage) {
        target.damageCooldownTime = 0;
        target.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), damage);
    }

    private static List<Echo> echoes(NightmareArena arena) { return WatchmakerGameTest.all(arena, Echo.class); }

    /** Grava 100 ticks, e o Eco repete os três golpes nos mesmos instantes com metade do dano. Gravando, não se usa de novo. */
    @GameTest(maxTicks = 300)
    public void relogioDeEco(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 812);
        var player = arena.player(helper, 0, 0);
        var husk = husk(arena, 0, 2);
        var watch = new ItemStack(SomniumItems.ECHO_WATCH);
        player.setItemInHand(InteractionHand.MAIN_HAND, watch);
        var log = new StringBuilder();
        var hits = new StringBuilder();
        float[] life = {200, 0};
        int[] start = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            player.doTick(); // é nele que o relógio grava
            if (now == 5) {
                watch.use(arena.level(), player, InteractionHand.MAIN_HAND);
                log.append(watch.getDamageValue()).append(player.getCooldowns().isOnCooldown(watch)).append(' ');
                player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(watch));
                watch.use(arena.level(), player, InteractionHand.MAIN_HAND);
                log.append(watch.getDamageValue()).append(' ');
            }
            for (int at : new int[] {15, 40, 70}) if (now == at) strike(arena, player, husk, 8);
            if (now == 80) {
                life[1] = 200 - husk.getHealth();
                life[0] = husk.getHealth();
                player.setPos(arena.at(9, 1, 9)); // o Eco luta sozinho
            }
            if (start[0] == 0 && !echoes(arena).isEmpty()) start[0] = now;
            if (now > 80 && husk.getHealth() < life[0] - 0.01) {
                hits.append(now - start[0]).append(' ');
                life[0] = husk.getHealth();
            }
            if (now != 230) return;
            float echoed = 200 - life[1] - husk.getHealth();
            int left = echoes(arena).size();
            boolean blamed = husk.getLastHurtByPlayer() == player;
            husk.discard();
            TestPlayers.leave(player);
            String[] ticks = hits.toString().trim().split(" ");
            boolean paced = ticks.length == 3 && Math.abs(Integer.parseInt(ticks[1]) - Integer.parseInt(ticks[0]) - 25) <= 1 && Math.abs(Integer.parseInt(ticks[2]) - Integer.parseInt(ticks[1]) - 30) <= 1;
            helper.assertTrue(log.toString().equals("1true 1 ") && start[0] > 100 && start[0] < 110 && paced && Math.abs(echoed - life[1] / 2) < 0.7 && left == 0 && blamed, log + "Eco em " + start[0] + ", golpes em " + hits + ", " + echoed + " de " + life[1] + ", sobraram " + left + ", culpa " + blamed);
            helper.succeed();
        });
    }

    /** Quem morre ou muda de mundo gravando não deixa Eco. */
    @GameTest(maxTicks = 200)
    public void gravacaoInterrompida(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 813);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.ECHO_WATCH));
        int[] most = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
            if (now == 50) player.setHealth(0);
            if (now < 120) player.doTick();
            most[0] = Math.max(most[0], echoes(arena).size());
            if (now != 150) return;
            TestPlayers.leave(player);
            helper.assertTrue(most[0] == 0, "um morto deixou Eco");
            helper.succeed();
        });
    }

    /** Em chefe, um quarto do dano. O golpe final do Eco dá Déjà Vu, e o barulho fica onde ele está, não no dono. */
    @GameTest(maxTicks = 300)
    public void ecoNoChefe(GameTestHelper helper) {
        var arena = WatchmakerGameTest.rose(helper, 814);
        var player = arena.player(helper, 0, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.ECHO_WATCH));
        var log = new StringBuilder();
        float[] life = {0, 0, 0};
        WeaverGameTest.ticks(helper, now -> {
            if (now > 280) return;
            player.setHealth(20);
            player.doTick();
            WatchmakerGameTest.wake(arena, player, now);
            var boss = WatchmakerGameTest.boss(arena);
            if (now == 25) {
                player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
                life[0] = boss.getHealth();
                WatchmakerGameTest.hit(arena, player, 5);
                life[0] -= boss.getHealth();
            }
            if (now > 20 && now < 125) player.setPos(boss.position().add(2, 0, 0));
            if (now == 60 || now == 90) WatchmakerGameTest.hit(arena, player, 20);
            if (now == 124) life[1] = boss.getHealth();
            if (now > 124) player.setPos(arena.at(12, 1, 12));
            if (now > 126 && life[2] == 0 && boss.getHealth() < life[1] - 0.6 * life[0]) {
                life[2] = life[1] - boss.getHealth();
                boss.setHealth(1);
            }
            if (now != 280) return;
            log.append(AdvancementGameTest.has(player, "deja_vu")).append(WatchmakerGameTest.hub(arena).state());
            WatchmakerGameTest.close(arena, player);
            helper.assertTrue(log.toString().equals("trueRESTING"), log + ", um golpe de 5 tira " + life[0] + ", o Eco tirou " + life[2]);
            helper.succeed();
        });
    }

    private static void record(NightmareArena arena, ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.ECHO_WATCH));
        player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
    }

    /** A própria dinamite, gravada, não volta pelas mãos do Eco. */
    @GameTest(maxTicks = 300)
    public void ecoNaoFereODono(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 816);
        var player = arena.player(helper, 0, 0);
        float[] least = {20};
        WeaverGameTest.ticks(helper, now -> {
            if (now > 250) return;
            player.doTick();
            if (now == 5) record(arena, player);
            if (now == 40) player.hurtServer(arena.level(), arena.level().damageSources().explosion(null, player), 6);
            if (now == 100) player.setHealth(20);
            if (now > 105) least[0] = Math.min(least[0], player.getHealth());
            if (now != 250) return;
            TestPlayers.leave(player);
            helper.assertTrue(least[0] == 20, "o Eco feriu o dono: " + least[0]);
            helper.succeed();
        });
    }

    /** O redutor do Tecelão no ar já está no golpe gravado: não vale outra vez. E a pausa do dono continua a dele. */
    @GameTest(maxTicks = 300)
    public void ecoNoTecelaoVoando(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 817);
        var boss = WeaverGameTest.boss(arena, 350, 350);
        var player = arena.player(helper, 0, 6);
        float[] life = new float[3];
        WeaverGameTest.ticks(helper, now -> {
            if (now > 250) return;
            player.setHealth(20);
            player.doTick();
            if (now == 5) record(arena, player);
            if (now == 40) {
                life[0] = boss.getHealth();
                boss.damageCooldownTime = 0;
                boss.hurtServer(arena.level(), arena.level().damageSources().explosion(null, player), 40);
                life[0] -= boss.getHealth();
            }
            if (now == 100) life[1] = boss.getHealth();
            if (now != 250) return;
            life[2] = life[1] - boss.getHealth();
            boss.discard();
            TestPlayers.leave(player);
            helper.assertTrue(life[0] > 0 && life[2] > life[0] * 0.15 && life[2] < life[0] * 0.3, "o golpe tirou " + life[0] + ", o Eco " + life[2]);
            helper.succeed();
        });
    }

    /** Quem morre enquanto o Eco repete leva o Eco junto. */
    @GameTest(maxTicks = 300)
    public void ecoAcabaComODono(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 818);
        var player = arena.player(helper, 0, 0);
        int[] seen = {0, 0};
        WeaverGameTest.ticks(helper, now -> {
            if (now > 150) return;
            if (now < 120) player.doTick();
            if (now == 5) record(arena, player);
            if (now == 118) seen[0] = echoes(arena).size();
            if (now == 120) player.setHealth(0);
            if (now != 125) return;
            seen[1] = echoes(arena).size();
            echoes(arena).forEach(net.minecraft.world.entity.Entity::discard);
            TestPlayers.leave(player);
            helper.assertTrue(seen[0] == 1 && seen[1] == 0, "Ecos antes " + seen[0] + ", depois " + seen[1]);
            helper.succeed();
        });
    }

    /** Uma catedral cortada na borda do que já existia pode não ter a gaveta: o relógio entrega a parte. */
    @GameTest(maxTicks = 100)
    public void premioSemGaveta(GameTestHelper helper) {
        var arena = WatchmakerGameTest.rose(helper, 819);
        var player = arena.player(helper, 0, 3);
        WeaverGameTest.ticks(helper, now -> {
            if (now > 35) return;
            player.setHealth(20);
            WatchmakerGameTest.wake(arena, player, now);
            if (now == 25) {
                WatchmakerGameTest.boss(arena).setHealth(1);
                WatchmakerGameTest.hit(arena, player, 30);
            }
            if (now != 35) return;
            SandmanGameTest.use(arena, player, arena.floor().above());
            String share = share(player);
            WatchmakerGameTest.close(arena, player);
            helper.assertTrue(share.equals("1111true "), share);
            helper.succeed();
        });
    }

    /** A Lente não estraga disfarce nenhum. */
    @GameTest(maxTicks = 60)
    public void lenteNaoEntrega(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 820);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SomniumItems.WATCHMAKER_LENS));
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            for (var type : List.of(dev.somnium.registry.SomniumEntities.PARALYSIS_SENTINEL, dev.somnium.registry.SomniumEntities.BARK_EYE, dev.somnium.registry.SomniumEntities.SLEEPLESS_RAM)) {
                var mob = type.create(arena.level(), EntitySpawnReason.COMMAND);
                if (mob instanceof dev.somnium.entity.ParalysisSentinel sentinel) sentinel.setGuise(dev.somnium.entity.ParalysisSentinel.Guise.WAITING);
                mob.setNoAi(true);
                mob.setPos(arena.at(0, 1, 5));
                arena.level().addFreshEntity(mob);
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
                log.append(WatchmakerLens.target(player) == null).append(' ');
                if (mob instanceof dev.somnium.entity.ParalysisSentinel sentinel) {
                    sentinel.setGuise(dev.somnium.entity.ParalysisSentinel.Guise.NONE);
                    log.append(WatchmakerLens.target(player) == mob).append(' ');
                }
                mob.discard();
            }
            TestPlayers.leave(player);
            helper.assertTrue(log.toString().equals("true true true true "), log.toString());
            helper.succeed();
        });
    }

    /** Na outra mão e com alguém na mira, até 24 blocos e sem parede no meio. */
    @GameTest(maxTicks = 60)
    public void lente(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 815);
        var player = arena.player(helper, 0, -12);
        var husk = husk(arena, 0, 8);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, husk.getEyePosition());
            log.append(WatchmakerLens.target(player) == null);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SomniumItems.WATCHMAKER_LENS));
            log.append(WatchmakerLens.target(player) == husk);
            husk.setInvisible(true);
            log.append(WatchmakerLens.target(player) == null);
            husk.setInvisible(false);
            BlockPos wall = BlockPos.containing(arena.at(0, 1, 0));
            for (int y = 0; y < 3; y++) arena.level().setBlockAndUpdate(wall.above(y), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            log.append(WatchmakerLens.target(player) == null);
            for (int y = 0; y < 3; y++) arena.level().removeBlock(wall.above(y), false);
            husk.setPos(arena.at(0, 1, 13.5));
            log.append(WatchmakerLens.target(player) == null);
            husk.discard();
            TestPlayers.leave(player);
            helper.assertTrue(log.toString().equals("truetruetruetruetrue"), log.toString());
            helper.succeed();
        });
    }

    @GameTest
    public void lupasNaCabeca(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        boolean fits = player.getEquipmentSlotForItem(new ItemStack(SomniumBlocks.WATCHMAKER_LOUPES)) == EquipmentSlot.HEAD;
        TestPlayers.leave(player);
        helper.assertTrue(fits, "as lupas não vão na cabeça");
        helper.succeed();
    }
}
