package dev.somnium.test;

import dev.somnium.block.GiantLavenderBlock;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class NatureGameTest {
    private static final BlockPos FLOOR = new BlockPos(3, 1, 3), PLANT = FLOOR.above();

    private static void floor(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 1, 6)) helper.setBlock(pos, block);
    }

    // Sem skyAccess, o teto de barreiras do teste segura o porco no alto.
    @GameTest(maxTicks = 120, skyAccess = true)
    public void nuvemAnulaQueda(GameTestHelper helper) {
        floor(helper, SomniumBlocks.DENSE_CLOUD);
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 32, 3.5));
        boolean[] bounced = {false};
        double[] lowest = {pig.getY()};
        helper.onEachTick(() -> { if (pig.getY() > lowest[0] + 0.01) bounced[0] = true; lowest[0] = Math.min(lowest[0], pig.getY()); });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(pig.onGround() && pig.getY() < helper.absolutePos(PLANT).getY() + 0.1, "parou em y relativo " + (pig.getY() - helper.absolutePos(BlockPos.ZERO).getY()));
            helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "vida " + pig.getHealth());
            helper.assertFalse(bounced[0], "quicou");
            helper.succeed();
        });
    }

    @GameTest
    public void lavandaGigante(GameTestHelper helper) {
        floor(helper, SomniumBlocks.DREAM_GRASS_BLOCK);
        GiantLavenderBlock.placeAt(helper.getLevel(), helper.absolutePos(PLANT));
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 2, 3.5));
        helper.runAfterDelay(5, () -> {
            var effect = pig.getEffect(MobEffects.SLOW_FALLING);
            helper.assertTrue(effect != null && effect.getDuration() >= 78 && effect.getDuration() <= 80, "efeito " + effect);
            helper.succeed();
        });
    }

    private static void breakGiant(GameTestHelper helper, int part, GameType mode, int drops) {
        floor(helper, SomniumBlocks.DREAM_GRASS_BLOCK);
        GiantLavenderBlock.placeAt(helper.getLevel(), helper.absolutePos(PLANT));
        for (int i = 0; i < 3; i++) helper.assertTrue(helper.getBlockState(PLANT.above(i)).getValue(GiantLavenderBlock.PART) == i, "parte " + i);
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        player.setGameMode(mode);
        player.gameMode.destroyBlock(helper.absolutePos(PLANT.above(part)));
        TestPlayers.leave(player);
        helper.runAfterDelay(3, () -> {
            for (int i = 0; i < 3; i++) helper.assertBlockPresent(Blocks.AIR, PLANT.above(i));
            int count = WoodGameTest.dropped(helper, PLANT, SomniumBlocks.GIANT_SPECTRAL_LAVENDER);
            helper.assertTrue(count == drops, "dropou " + count);
            helper.succeed();
        });
    }

    @GameTest
    public void quebrarBase(GameTestHelper helper) { breakGiant(helper, 0, GameType.SURVIVAL, 1); }

    @GameTest
    public void quebrarMeio(GameTestHelper helper) { breakGiant(helper, 1, GameType.SURVIVAL, 1); }

    @GameTest
    public void quebrarTopo(GameTestHelper helper) { breakGiant(helper, 2, GameType.SURVIVAL, 1); }

    @GameTest
    public void quebrarTopoNoCriativo(GameTestHelper helper) { breakGiant(helper, 2, GameType.CREATIVE, 0); }

    @GameTest
    public void plantarAGigante(GameTestHelper helper) {
        floor(helper, SomniumBlocks.DREAM_GRASS_BLOCK);
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.GIANT_SPECTRAL_LAVENDER, 2));
        WoodGameTest.useOn(helper, player, FLOOR);
        helper.assertTrue(helper.getBlockState(PLANT.above(2)).is(SomniumBlocks.GIANT_SPECTRAL_LAVENDER), "não colocou as 3 partes");
        helper.setBlock(new BlockPos(5, 4, 5), Blocks.STONE);
        WoodGameTest.useOn(helper, player, new BlockPos(5, 1, 5));
        TestPlayers.leave(player);
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, 2, 5));
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 4, 5));
        helper.succeed();
    }

    private static boolean survives(GameTestHelper helper, Block plant, Block soil) {
        helper.setBlock(FLOOR, soil);
        return plant.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(PLANT));
    }

    @GameTest
    public void plantio(GameTestHelper helper) {
        for (Block plant : new Block[] {SomniumBlocks.SPECTRAL_LAVENDER, SomniumBlocks.GIANT_SPECTRAL_LAVENDER}) {
            for (Block soil : new Block[] {SomniumBlocks.DREAM_GRASS_BLOCK, SomniumBlocks.DREAM_DIRT, Blocks.DIRT, SomniumBlocks.INSOMNIA_STONE})
                helper.assertTrue(survives(helper, plant, soil), plant + " devia viver em " + soil);
            for (Block soil : new Block[] {Blocks.STONE, SomniumBlocks.DREAM_STONE})
                helper.assertFalse(survives(helper, plant, soil), plant + " não devia viver em " + soil);
        }
        helper.assertTrue(survives(helper, Blocks.OAK_SAPLING, SomniumBlocks.DREAM_DIRT), "muda comum na Terra Onírica");
        helper.assertFalse(survives(helper, Blocks.OAK_SAPLING, SomniumBlocks.INSOMNIA_STONE), "muda comum na Pedra de Insônia");
        helper.succeed();
    }

    @GameTest
    public void gramaEspalha(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos grass = new BlockPos(2, 1, 2), covered = new BlockPos(5, 1, 5);
        floor(helper, SomniumBlocks.DREAM_DIRT);
        helper.setBlock(grass, SomniumBlocks.DREAM_GRASS_BLOCK);
        helper.setBlock(grass.above(2), Blocks.GLOWSTONE);
        helper.setBlock(covered, SomniumBlocks.DREAM_GRASS_BLOCK);
        helper.setBlock(covered.above(), Blocks.STONE);
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < 200; i++) for (BlockPos pos : new BlockPos[] {grass, covered}) {
                BlockPos at = helper.absolutePos(pos);
                if (level.getBlockState(at).is(SomniumBlocks.DREAM_GRASS_BLOCK)) level.getBlockState(at).randomTick(level, at, level.getRandom());
            }
            helper.assertBlockPresent(SomniumBlocks.DREAM_GRASS_BLOCK, new BlockPos(3, 1, 2));
            helper.assertBlockPresent(SomniumBlocks.DREAM_DIRT, covered);
            helper.succeed();
        });
    }

    @GameTest
    public void luz(GameTestHelper helper) {
        helper.assertTrue(SomniumBlocks.SPECTRAL_LAVENDER.defaultBlockState().getLightEmission() == 12, "Lavanda");
        helper.assertTrue(SomniumBlocks.GIANT_SPECTRAL_LAVENDER.defaultBlockState().getLightEmission() == 12, "Lavanda Gigante");
        helper.succeed();
    }
}
