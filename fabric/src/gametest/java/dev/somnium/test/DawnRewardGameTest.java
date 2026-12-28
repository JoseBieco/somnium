package dev.somnium.test;

import java.util.List;

import dev.somnium.block.AlarmClockBlock;
import dev.somnium.block.ClockBlockEntity;
import dev.somnium.block.ClockFaceBlock;
import dev.somnium.block.DawnChestBlock;
import dev.somnium.boss.waker.DawnHubBlockEntity;
import dev.somnium.boss.waker.TowerLayout;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** O prêmio do Despertador, a Corda e os relógios. */
public class DawnRewardGameTest {
    private static BlockPos chest(NightmareArena arena) {
        BlockPos pos = TowerLayout.at(arena.floor(), Direction.NORTH, TowerLayout.CHEST);
        if (!arena.level().getBlockState(pos).is(SomniumBlocks.DAWN_CHEST)) arena.level().setBlockAndUpdate(pos, SomniumBlocks.DAWN_CHEST.defaultBlockState().setValue(DawnChestBlock.FACING, Direction.SOUTH));
        return pos;
    }

    private static void open(NightmareArena arena, ServerPlayer player) {
        BlockPos pos = chest(arena);
        arena.level().getBlockState(pos).useWithoutItem(arena.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    private static String share(ServerPlayer player) {
        var bag = player.getInventory();
        int ingots = bag.countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.somnium.Somnium.id("lunarite_ingot"))), gears = bag.countItem(SomniumItems.SPECTRAL_GEAR);
        return "" + bag.countItem(SomniumItems.WINDING_KEY) + bag.countItem(SomniumBlocks.WAKER_PLUSH.asItem()) + bag.countItem(SomniumBlocks.ALARM_CLOCK.asItem()) + (ingots >= 4 && ingots <= 8 && gears >= 1 && gears <= 3) + " ";
    }

    private static boolean isOpen(NightmareArena arena) { return arena.level().getBlockState(chest(arena)).getValue(DawnChestBlock.OPEN); }

    /** Cada um tira do baú a sua parte, uma vez só, mesmo com o mundo recarregado no meio; e a tampa fecha depois do último. */
    @GameTest(maxTicks = 200)
    public void premioDeCadaUm(GameTestHelper helper) {
        var arena = WakerGameTest.mirante(helper, 530);
        var first = arena.player(helper, 0, 5);
        var second = arena.player(helper, 4, 5);
        var log = new StringBuilder();
        int[] xp = {0};
        chest(arena);
        WeaverGameTest.ticks(helper, now -> {
            first.setHealth(20);
            second.setHealth(20);
            WakerGameTest.wake(arena, first, now);
            if (now == 25) {
                open(arena, first);
                log.append(first.getInventory().countItem(SomniumItems.WINDING_KEY)).append(isOpen(arena)).append(' ');
                WakerGameTest.boss(arena).setHealth(1);
                WakerGameTest.boss(arena).setInvulnerableTime(0);
                WakerGameTest.hit(arena, first, WakerPart.Kind.KEY);
                log.append(WakerGameTest.hub(arena).state()).append(' ');
                xp[0] = arena.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(arena.floor()).inflate(30)).stream().mapToInt(ExperienceOrb::getValue).sum();
            }
            if (now == 30) {
                log.append(isOpen(arena)).append(' ');
                open(arena, first);
                open(arena, first);
                log.append(share(first));
                var hub = WakerGameTest.hub(arena);
                var saved = hub.saveCustomOnly(arena.level().registryAccess());
                hub.boss().discard();
                arena.level().removeBlock(arena.floor(), false);
                arena.level().setBlockAndUpdate(arena.floor(), SomniumBlocks.DAWN_HUB.defaultBlockState());
                WakerGameTest.hub(arena).loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), saved));
            }
            if (now == 40) {
                log.append(isOpen(arena)).append(' ');
                open(arena, second);
                log.append(share(second));
            }
            if (now != 45) return;
            log.append(isOpen(arena));
            WakerGameTest.close(arena, first, second);
            helper.assertTrue(log.toString().equals("0false RESTING true 111true true 111true false") && xp[0] == DawnHubBlockEntity.FIRST_EXPERIENCE, log + ", XP " + xp[0]);
            helper.succeed();
        });
    }

    /** O olho na tela segue as marcas e fecha com o fim da luta. */
    @GameTest(maxTicks = 300)
    public void olhoSegueAsMarcas(GameTestHelper helper) {
        var arena = WakerGameTest.mirante(helper, 531);
        var player = arena.player(helper, 0, 8);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            WakerGameTest.wake(arena, player, now);
            if (now == 25) WakerGameTest.boss(arena).startRing();
            if (now == 100 || now == 140) log.append(player.hasEffect(SomniumEffects.WAKING) ? player.getEffect(SomniumEffects.WAKING).getAmplifier() + 1 : 0).append(' ');
            if (now == 141) {
                WakerGameTest.boss(arena).setHealth(1);
                WakerGameTest.boss(arena).setInvulnerableTime(0);
                WakerGameTest.hit(arena, player, WakerPart.Kind.KEY);
            }
            if (now != 143) return;
            log.append(player.hasEffect(SomniumEffects.WAKING));
            WakerGameTest.close(arena, player);
            helper.assertTrue(log.toString().equals("0 1 false"), log.toString());
            helper.succeed();
        });
    }

    /** Só os itens de tempo do mod, e a própria Corda fica em recarga. Sem nada para zerar, não gasta uso. */
    @GameTest
    public void cordaZeraRecarga(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var key = new ItemStack(SomniumItems.WINDING_KEY);
        var glass = new ItemStack(SomniumItems.DREAM_HOURGLASS);
        var pearl = new ItemStack(Items.ENDER_PEARL);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        player.getInventory().add(glass);
        player.getInventory().add(pearl);
        key.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        boolean spared = key.getDamageValue() == 0 && !player.getCooldowns().isOnCooldown(key);
        for (ItemStack stack : List.of(new ItemStack(SomniumItems.DREAM_HOURGLASS), new ItemStack(SomniumItems.SPECTRAL_HAND_BELL), new ItemStack(Items.ENDER_PEARL))) player.getCooldowns().addCooldown(stack, 500);
        player.getInventory().add(new ItemStack(SomniumItems.SPECTRAL_HAND_BELL));
        key.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        var cooldowns = player.getCooldowns();
        String state = spared + " " + cooldowns.isOnCooldown(new ItemStack(SomniumItems.DREAM_HOURGLASS)) + " " + cooldowns.isOnCooldown(new ItemStack(SomniumItems.SPECTRAL_HAND_BELL)) + " " + cooldowns.isOnCooldown(new ItemStack(Items.ENDER_PEARL)) + " " + cooldowns.isOnCooldown(key) + " " + key.getDamageValue();
        TestPlayers.leave(player);
        helper.assertTrue(state.equals("true false false true true 1"), state);
        helper.succeed();
    }

    /** Nove viram um, para cada lado; quebrado um, os outros voltam a ser relógios soltos. */
    @GameTest
    public void mostradorJunta(GameTestHelper helper) {
        var level = helper.getLevel();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos middle = helper.absolutePos(new BlockPos(4, 4, 4));
            var alone = SomniumBlocks.CLOCK_FACE.defaultBlockState().setValue(ClockFaceBlock.FACING, facing);
            for (int across = -1; across <= 1; across++) for (int up = -1; up <= 1; up++) level.setBlockAndUpdate(middle.relative(facing.getClockWise(), across).above(up), alone);
            int left = level.getBlockState(middle.relative(facing.getClockWise()).above()).getValue(ClockFaceBlock.PART), center = level.getBlockState(middle).getValue(ClockFaceBlock.PART), right = level.getBlockState(middle.relative(facing.getCounterClockWise()).below()).getValue(ClockFaceBlock.PART);
            level.removeBlock(middle.above(), false);
            int after = level.getBlockState(middle).getValue(ClockFaceBlock.PART);
            for (int across = -1; across <= 1; across++) for (int up = -1; up <= 1; up++) level.removeBlock(middle.relative(facing.getClockWise(), across).above(up), false);
            helper.assertTrue(left == 1 && center == ClockFaceBlock.MIDDLE && right == 9 && after == ClockFaceBlock.ALONE, facing + ": " + left + ", " + center + ", " + right + "; depois " + after);
        }
        helper.succeed();
    }

    /** O dia começa às seis; meio-dia é o tick 6.000 e meia-noite, o 18.000. E o de mesa sente a redstone. */
    @GameTest
    public void relogiosMarcamAHora(GameTestHelper helper) {
        helper.assertTrue(ClockBlockEntity.worldMinutes(0) == 360 && ClockBlockEntity.worldMinutes(6000) == 0 && ClockBlockEntity.worldMinutes(18_000) == 0 && Math.abs(ClockBlockEntity.worldMinutes(9500) - 210) < 0.01, "horas erradas");
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, SomniumBlocks.ALARM_CLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        boolean on = level.getBlockState(pos).getValue(AlarmClockBlock.POWERED);
        level.removeBlock(pos.east(), false);
        helper.assertTrue(on && !level.getBlockState(pos).getValue(AlarmClockBlock.POWERED), "não sentiu a redstone: " + on);
        helper.succeed();
    }
}
