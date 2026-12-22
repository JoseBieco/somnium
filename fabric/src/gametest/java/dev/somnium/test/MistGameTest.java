package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class MistGameTest {
    private static void wall(GameTestHelper helper, int x, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(x, 2, 1, x, 5, 6)) helper.setBlock(pos, block);
    }

    @GameTest
    public void naoVe(GameTestHelper helper) {
        var zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(1.5, 2, 3.5));
        var player = TestPlayers.join(helper, new Vec3(6.5, 2, 3.5));
        boolean before = zombie.hasLineOfSight(player);
        wall(helper, 4, SomniumBlocks.SOLID_MIST);
        boolean behind = zombie.hasLineOfSight(player), playerSees = player.hasLineOfSight(zombie);
        TestPlayers.leave(player);
        helper.assertTrue(before, "zumbi não via sem Névoa");
        helper.assertFalse(behind, "zumbi vê através da Névoa");
        helper.assertTrue(playerSees, "jogador não vê através da Névoa");
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void perdeOAlvo(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) helper.setBlock(pos, Blocks.STONE);
        var zombie = helper.spawn(EntityTypes.ZOMBIE, new Vec3(1.5, 2, 3.5));
        zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        var player = TestPlayers.join(helper, new Vec3(6.5, 2, 3.5));
        zombie.setTarget(player);
        int[] tick = {0};
        helper.onEachTick(() -> {
            int now = ++tick[0];
            boolean chasing = zombie.getTarget() == player;
            if (now == 30) {
                if (!chasing) TestPlayers.leave(player);
                helper.assertTrue(chasing, "não perseguia antes da Névoa");
                wall(helper, 4, SomniumBlocks.SOLID_MIST);
            }
            if (now == 110) {
                TestPlayers.leave(player);
                helper.assertFalse(chasing, "ainda persegue 80 ticks depois");
                helper.succeed();
            }
        });
    }

    @GameTest
    public void flechaPassa(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(3, 2, 1, 5, 6, 3)) helper.setBlock(pos, SomniumBlocks.SOLID_MIST);
        var through = helper.spawn(EntityTypes.ARROW, new Vec3(1, 5, 2.5));
        var free = helper.spawn(EntityTypes.ARROW, new Vec3(1, 5, 5.5));
        through.setDeltaMovement(1, 0, 0);
        free.setDeltaMovement(1, 0, 0);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            helper.assertTrue(through.getX() > helper.absoluteVec(new Vec3(5, 0, 0)).x, "flecha parou em " + through.getX());
            helper.assertTrue(through.getDeltaMovement().distanceTo(free.getDeltaMovement()) < 1e-6, through.getDeltaMovement() + " contra " + free.getDeltaMovement());
        }).thenSucceed();
    }

    @GameTest(maxTicks = 400)
    public void faixas(GameTestHelper helper) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        var chunks = NightmareBlocksGameTest.chunksWhere(plane, 40, 600, b -> b.stream().anyMatch(NightmareBlocksGameTest.NIGHTMARE) && !b.stream().allMatch(NightmareBlocksGameTest.NIGHTMARE));
        chunks.addAll(NightmareBlocksGameTest.chunks(plane, 20, 2000, NightmareBlocksGameTest.NIGHTMARE));
        int[] mist = {0};
        for (var chunk : chunks) NightmareBlocksGameTest.each(plane, chunk, SomniumBlocks.SOLID_MIST, pos -> {
            mist[0]++;
            // A borda do bioma ondula com a altura; a faixa é decidida no pé da coluna, até 3 blocos abaixo.
            boolean near = false;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int i = 1; i <= 8; i++) for (int down = 0; down <= 3; down++) near |= !plane.getBiome(pos.relative(d, i).below(down)).is(Somnium.NIGHTMARE);
            helper.assertTrue(near, "Névoa longe da fronteira em " + pos);
        });
        System.out.println("NEVOA em 60 chunks: " + mist[0]);
        helper.assertTrue(mist[0] > 0, "nenhuma Névoa");
        helper.succeed();
    }
}
