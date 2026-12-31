package dev.somnium.test;

import dev.somnium.block.PosedPlushBlock;
import dev.somnium.entity.OwlPerch;
import dev.somnium.entity.OwlWatch;
import dev.somnium.entity.PillowOwl;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PillowOwlGameTest {
    private static void give(ServerPlayer player, PillowOwl owl, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(owl, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    private static java.util.List<PillowOwl> owls(NightmareArena arena) { return arena.level().getEntitiesOfClass(PillowOwl.class, new AABB(arena.floor()).inflate(40)); }

    private static void leaves(NightmareArena arena, int x, int z) { for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) arena.level().setBlockAndUpdate(arena.floor().offset(x + dx, 4, z + dz), SomniumBlocks.DREAM_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true)); }

    /** Dorme no galho; agachado ninguém a acorda, e correndo, sim: ela troca de galho e volta a dormir. */
    @GameTest(maxTicks = 700)
    public void acordaETrocaDeGalho(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 560);
        leaves(arena, 0, 0);
        leaves(arena, 7, 0);
        PillowOwl owl = arena.spawn(SomniumEntities.PILLOW_OWL, 0, 5, 0);
        var player = arena.player(helper, -16, -16);
        boolean[] seen = new boolean[3];
        double[] moved = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 60) seen[0] = owl.isAsleep();
            if (now == 61) owl.startle(player.position());
            if (now == 62) seen[1] = !owl.isAsleep();
            if (now > 62) moved[0] = Math.max(moved[0], owl.position().subtract(arena.at(0, 5, 0)).horizontalDistance());
            if (now < 300 || !owl.isAsleep() && now < 690) return;
            seen[2] = owl.isAsleep() && arena.level().getBlockState(owl.getOnPos()).is(SomniumBlocks.DREAM_LEAVES);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(seen[0] && seen[1] && seen[2] && moved[0] > 2, "dormia " + seen[0] + ", acordou " + seen[1] + ", dormiu em outro galho " + seen[2] + ", andou " + moved[0]);
            helper.succeed();
        });
    }

    /** Vai ao ombro, sobrevive a cair e a desligar, e desce onde se agacha e pula. Nunca há duas. */
    @GameTest(maxTicks = 500)
    public void ombro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 561);
        var player = arena.player(helper, 0, 0);
        PillowOwl owl = arena.spawn(SomniumEntities.PILLOW_OWL, 2, 1, 0);
        var log = new StringBuilder();
        int[] step = {0};
        WeaverGameTest.ticks(helper, now -> {
            var perch = (OwlPerch) player;
            if (now == 5) give(player, owl, new ItemStack(Items.GLOW_BERRIES));
            if (now == 6) log.append(owl.isTame()).append(' ');
            if (now > 6 && step[0] == 0 && perch.somnium$owls() != 0) {
                step[0] = now;
                log.append("ombro ").append(owls(arena).size()).append(' ');
                player.fallDistance = 6;
            }
            if (step[0] == 0) return;
            if (now == step[0] + 40) {
                log.append(perch.somnium$owls() != 0).append(' ');
                player.fallDistance = 0;
                var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess());
                player.saveWithoutId(output);
                log.append(output.buildResult().toString().contains("pillow_owl")).append(' ');
                perch.somnium$release();
            }
            if (now != step[0] + 45) return;
            var left = owls(arena);
            log.append(perch.somnium$owls()).append(' ').append(left.size()).append(' ').append(!left.isEmpty() && left.getFirst().isOrderedToSit() && left.getFirst().isOwnedBy(player));
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(log.toString().equals("true ombro 0 true true 0 1 true"), log.toString());
            helper.succeed();
        });
    }

    /** Vê o Rastejante escondido e o Insone disfarçado; não se importa com bicho manso nem com quem está longe. */
    @GameTest
    public void vigia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 562);
        var player = arena.player(helper, 0, 0);
        arena.spawn(SomniumEntities.MIST_RAM, 2, 1, 0);
        var far = arena.spawn(SomniumEntities.SLEEPLESS_RAM, 14, 1, 0);
        boolean calm = OwlWatch.threat(player) == null;
        var ram = arena.spawn(SomniumEntities.SLEEPLESS_RAM, 9, 1, 0);
        boolean fake = OwlWatch.threat(player) == ram;
        var crawler = arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 0, 1, 5);
        boolean hidden = OwlWatch.threat(player) == crawler;
        far.discard();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(calm && fake && hidden, "calma " + calm + ", Insone " + fake + ", Rastejante " + hidden);
        helper.succeed();
    }

    /** Uma pena no tempo certo, uma ao morrer, e só nasce sobre copa ou galho. */
    @GameTest(maxTicks = 60)
    public void penaENascimento(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 563);
        PillowOwl owl = arena.spawn(SomniumEntities.PILLOW_OWL, 0, 1, 0);
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess());
        owl.saveWithoutId(output);
        var saved = output.buildResult();
        int wait = saved.getIntOr("FeatherTime", 0);
        saved.putInt("FeatherTime", 3);
        owl.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), saved));
        leaves(arena, 8, 8);
        boolean leaf = spawns(arena, arena.floor().offset(8, 5, 8)), floor = spawns(arena, arena.floor().offset(-8, 1, -8));
        helper.runAfterDelay(20, () -> {
            int one = feathers(arena);
            owl.kill(arena.level());
            int two = feathers(arena);
            arena.close();
            helper.assertTrue(wait >= PillowOwl.FEATHER_MIN && wait < PillowOwl.FEATHER_MAX && one == 1 && two == 2 && leaf && !floor, "espera " + wait + ", penas " + one + " e " + two + ", na copa " + leaf + ", no chão " + floor);
            helper.succeed();
        });
    }

    private static boolean spawns(NightmareArena arena, BlockPos pos) { return SpawnPlacements.checkSpawnRules(SomniumEntities.PILLOW_OWL, arena.level(), EntitySpawnReason.NATURAL, pos, arena.level().getRandom()); }

    private static int feathers(NightmareArena arena) { return arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(12), item -> item.getItem().is(SomniumItems.SLUMBER_FEATHER)).stream().mapToInt(item -> item.getItem().getCount()).sum(); }

    /** A Sentinela de pano cobre o rosto só enquanto a olham; a Coruja de pano abre um olho ao toque e o fecha. */
    @GameTest(maxTicks = 120)
    public void pelucias(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 564);
        var player = arena.player(helper, 0, 0);
        BlockPos shy = arena.floor().offset(0, 1, 4), sleepy = arena.floor().offset(-4, 1, 0);
        arena.level().setBlockAndUpdate(shy, SomniumBlocks.SENTINEL_PLUSH.defaultBlockState());
        arena.level().setBlockAndUpdate(sleepy, SomniumBlocks.OWL_PLUSH.defaultBlockState());
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setYRot(now < 30 ? 0 : 180);
            player.setYHeadRot(now < 30 ? 0 : 180);
            if (now == 25 || now == 50) log.append(posed(arena, shy)).append(' ');
            if (now == 50) arena.level().getBlockState(sleepy).useWithoutItem(arena.level(), player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(sleepy), net.minecraft.core.Direction.UP, sleepy, false));
            if (now == 60 || now == 100) log.append(posed(arena, sleepy)).append(' ');
            if (now != 101) return;
            TestPlayers.leave(player);
            for (BlockPos pos : new BlockPos[] {shy, sleepy}) arena.level().removeBlock(pos, false);
            arena.close();
            helper.assertTrue(log.toString().equals("true false true false "), log.toString());
            helper.succeed();
        });
    }

    private static boolean posed(NightmareArena arena, BlockPos pos) { return arena.level().getBlockState(pos).getValue(PosedPlushBlock.POSED); }

    /** O dono sai do jogo com ela a caminho: o servidor segue, e ela fica. */
    @GameTest(maxTicks = 220)
    public void donoSome(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 566);
        var owls = new java.util.ArrayList<PillowOwl>();
        ServerPlayer[] players = new ServerPlayer[4];
        int[] settled = {0};
        for (int i = 0; i < 4; i++) {
            players[i] = arena.player(helper, -12 + i * 8, -10);
            PillowOwl owl = arena.spawn(SomniumEntities.PILLOW_OWL, -12 + i * 8, 1, 2);
            owl.tame(players[i]);
            owls.add(owl);
        }
        WeaverGameTest.ticks(helper, now -> {
            for (int i = 0; i < 4; i++) if (now == 104 + i) {
                if (((OwlPerch) players[i]).somnium$owls() != 0) settled[0]++; // já no ombro: vai com ele
                TestPlayers.leave(players[i]);
            }
            if (now != 118) return;
            long left = owls.stream().filter(PillowOwl::isAlive).count();
            arena.close();
            helper.assertTrue(left + settled[0] == 4 && left > 0, "sobraram " + left + ", no ombro " + settled[0]);
            helper.succeed();
        });
    }

    private static void press(ServerPlayer player, boolean jump, boolean shift) {
        player.setShiftKeyDown(shift);
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(false, false, false, false, jump, shift, false));
    }

    /** Só desce em chão firme e sem as Asas, que decolam com o mesmo gesto. */
    @GameTest(maxTicks = 260)
    public void soDesceNoChao(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 567);
        var player = arena.player(helper, 0, 0);
        var perch = (OwlPerch) player;
        PillowOwl owl = arena.spawn(SomniumEntities.PILLOW_OWL, 1, 1, 0);
        owl.tame(player);
        var log = new StringBuilder();
        int[] step = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (step[0] == 0) {
                player.setOnGround(true);
                if (perch.somnium$owls() == 0) return;
                step[0] = now + 30;
            }
            int at = now - step[0];
            if (at == 0 || at == 10 || at == 20) {
                player.setOnGround(at != 0);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, at == 10 ? new ItemStack(SomniumItems.TWILIGHT_WINGS) : ItemStack.EMPTY);
                press(player, true, true);
            }
            if (at == 3 || at == 13 || at == 23) {
                log.append(perch.somnium$owls() != 0).append(' ');
                press(player, false, false);
            }
            if (at != 24) return;
            String company = arena.company(player);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(log.toString().equals("true true false "), log + company);
            helper.succeed();
        });
    }

    /** Do chão, a maioria volta depressa a um galho. Mirando só perto dele, elas paravam no ar ao lado da copa e caíam de novo: 8 de 30 chegavam a tempo; mirando nele, 26. */
    @GameTest(maxTicks = 540)
    public void voltaDoChaoAoGalho(GameTestHelper helper) {
        var owls = new java.util.HashMap<PillowOwl, NightmareArena>();
        for (int i = 0; i < 15; i++) {
            var arena = NightmareArena.open(helper, 645 + i);
            leaves(arena, 0, 0);
            leaves(arena, 7, 0);
            owls.put(arena.spawn(SomniumEntities.PILLOW_OWL, i % 2 == 0 ? 4 : 1, 1, 0), arena);
        }
        var slept = new java.util.HashSet<PillowOwl>();
        WeaverGameTest.ticks(helper, now -> {
            for (PillowOwl owl : owls.keySet()) if (owl.isAsleep()) slept.add(owl);
            if (now != 500) return;
            owls.values().forEach(NightmareArena::close);
            helper.assertTrue(slept.size() >= 10, "só " + slept.size() + " de 15 voltaram a um galho");
            helper.succeed();
        });
    }
}
