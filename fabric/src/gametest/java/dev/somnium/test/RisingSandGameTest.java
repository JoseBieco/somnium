package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.entity.RisingBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RisingSandGameTest {
    /** Piso que segura os itens que caem de volta. */
    private static void floor(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) helper.setBlock(pos, Blocks.STONE);
    }

    private static AABB column(GameTestHelper helper) {
        return new AABB(helper.absolutePos(new BlockPos(3, 0, 3))).inflate(3, 2, 3).expandTowards(0, 90, 0);
    }

    private static int items(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, column(helper), e -> e.getItem().is(SomniumBlocks.TIME_SAND.asItem())).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static int rising(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(RisingBlockEntity.class, column(helper)).size();
    }

    @GameTest(maxTicks = 260, skyAccess = true)
    public void pontaDeCima(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(3, 50, 3), Blocks.STONE);
        for (int y = 49; y >= 10; y--) helper.setBlock(new BlockPos(3, y, 3), SomniumBlocks.TIME_SAND);
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            helper.assertBlockPresent(SomniumBlocks.TIME_SAND, new BlockPos(3, 10, 3));
            var player = TestPlayers.join(helper, new Vec3(1.5, 48, 3.5));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 49, 3)));
            TestPlayers.leave(player);
            helper.assertTrue(items(helper) == 1, items(helper) + " itens na quebra"); // depois ele rola para longe
        }).thenIdle(200).thenExecute(() -> {
            for (int y = 11; y <= 49; y++) helper.assertBlockPresent(SomniumBlocks.TIME_SAND, new BlockPos(3, y, 3));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 10, 3));
            helper.assertTrue(rising(helper) == 0, rising(helper) + " no ar");
        }).thenSucceed();
    }

    @GameTest(maxTicks = 200, skyAccess = true)
    public void semTeto(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(3, 2, 3), SomniumBlocks.TIME_SAND);
        double[] top = {0};
        int[] dropped = {-1};
        helper.onEachTick(() -> {
            helper.getLevel().getEntitiesOfClass(RisingBlockEntity.class, column(helper)).forEach(e -> top[0] = Math.max(top[0], helper.relativeVec(e.position()).y));
            if (top[0] > 0 && dropped[0] < 0 && rising(helper) == 0) dropped[0] = items(helper); // na hora em que some; depois o item rola
        });
        helper.startSequence().thenIdle(130).thenExecute(() -> {
            helper.assertTrue(dropped[0] == 1, dropped[0] + " itens");
            helper.assertTrue(top[0] > 63 && top[0] < 67, "subiu até " + top[0]);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 100, skyAccess = true)
    public void tetoOcupado(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(3, 12, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 11, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 11, 3), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(3, 5, 3), SomniumBlocks.TIME_SAND);
        helper.startSequence().thenIdle(50).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.WALL_TORCH, new BlockPos(3, 11, 3));
            helper.assertTrue(items(helper) == 1 && rising(helper) == 0, items(helper) + " itens, " + rising(helper) + " no ar");
        }).thenSucceed();
    }

    @GameTest(maxTicks = 60, skyAccess = true)
    public void recarrega(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 2, 3), SomniumBlocks.TIME_SAND);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            var level = helper.getLevel();
            var old = level.getEntitiesOfClass(RisingBlockEntity.class, column(helper)).getFirst();
            helper.assertTrue(old.getY() > old.getStartPos().getY() + 1, "ainda não subiu");
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            old.saveWithoutId(out);
            old.discard();
            var loaded = new RisingBlockEntity(SomniumEntities.RISING_BLOCK, level);
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            helper.assertTrue(loaded.getBlockState().is(SomniumBlocks.TIME_SAND) && loaded.getStartPos().getY() == old.getStartPos().getY(),
                loaded.getBlockState() + " de " + loaded.getStartPos());
        }).thenSucceed();
    }

    @GameTest(maxTicks = 400)
    public void colunas(GameTestHelper helper) {
        var plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        int[] columns = {0};
        for (var chunk : NightmareBlocksGameTest.chunks(plane, 50, 2000, b -> b.equals("broken_clock_abyss"))) NightmareBlocksGameTest.each(plane, chunk, SomniumBlocks.TIME_SAND, pos -> {
            var above = plane.getBlockState(pos.above());
            if (above.is(SomniumBlocks.TIME_SAND)) return;
            columns[0]++;
            helper.assertTrue(above.isCollisionShapeFullBlock(plane, pos.above()), "coluna sem teto em " + pos + ": " + above);
        });
        System.out.println("COLUNAS de areia em 50 chunks: " + columns[0]);
        helper.assertTrue(columns[0] >= 10, "só " + columns[0] + " colunas");
        helper.succeed();
    }
}
