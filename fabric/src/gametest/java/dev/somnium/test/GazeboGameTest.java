package dev.somnium.test;

import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public class GazeboGameTest {
    @GameTest(maxTicks = 400)
    public void vinte(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = StructureSite.build(helper, "allay_gazebo", 11, 0, 20);
        int[] enterable = {0};
        for (var start : all) {
            var box = start.getBoundingBox();
            helper.assertTrue(StructureSite.find(plane, start, Blocks.BELL).size() == 1, "sem Sino em " + box);
            var chests = StructureSite.find(plane, start, Blocks.CHEST);
            helper.assertTrue(chests.size() == 1 && StructureSite.hasLoot(plane, chests.getFirst(), "allay_gazebo"), "baú: " + chests);
            for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) {
                BlockPos floor = new BlockPos(x, box.minY(), z);
                // O canto da caixa fica fora do octógono e pode ter copa de árvore.
                if (Math.hypot(x - box.getCenter().getX(), z - box.getCenter().getZ()) > 5.1) continue;
                helper.assertTrue(!plane.getBlockState(floor.below()).isAir(), "piso sobre o vazio em " + floor);
            }
            helper.assertTrue(StructureSite.find(plane, start, SomniumBlocks.LIGHT_STRAND).stream().allMatch(p -> plane.getBlockState(p).canSurvive(plane, p)), "fio de luz solto");
            var bell = StructureSite.find(plane, start, Blocks.BELL).getFirst();
            if (StructureSite.around(plane, box, box.minY() + 1).stream().anyMatch(from -> StructureSite.reaches(StructureSite.walk(plane, from, box.inflatedBy(1)), bell.below(3)))) enterable[0]++;
        }
        helper.assertTrue(enterable[0] == 20, "só se entra em " + enterable[0]);
        helper.runAfterDelay(20, () -> {
            for (var start : all) {
                var allays = StructureSite.entities(plane, start, CloudAllay.class);
                helper.assertTrue(allays.size() == 2 && allays.stream().allMatch(CloudAllay::isPersistenceRequired), allays.size() + " Allays em " + start.getBoundingBox());
            }
            for (var start : all) StructureSite.release(plane, start);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void sinoFunciona(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.build(helper, "allay_gazebo", 11, 25, 1).getFirst();
        helper.runAfterDelay(20, () -> {
            var bell = StructureSite.find(plane, start, Blocks.BELL).getFirst();
            ((net.minecraft.world.level.block.BellBlock) Blocks.BELL).attemptToRing(plane, bell, net.minecraft.core.Direction.NORTH);
            helper.assertTrue(!StructureSite.entities(plane, start, Updraft.class).isEmpty(), "nenhum Allay respondeu");
            StructureSite.release(plane, start);
            helper.succeed();
        });
    }
}
