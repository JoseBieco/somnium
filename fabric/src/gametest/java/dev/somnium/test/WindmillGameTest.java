package dev.somnium.test;

import dev.somnium.entity.WindmillSails;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public class WindmillGameTest {
    @GameTest(maxTicks = 400)
    public void vinteESobe(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = StructureSite.build(helper, "hanging_windmill", 12, 0, 20);
        int climbable = 0;
        String last = "";
        for (var start : all) {
            var box = start.getBoundingBox();
            helper.assertTrue(box.getYSpan() == 28, "altura " + box.getYSpan());
            var chests = StructureSite.find(plane, start, Blocks.CHEST);
            helper.assertTrue(chests.size() == 1 && StructureSite.hasLoot(plane, chests.getFirst(), "hanging_windmill") && chests.getFirst().getY() == box.minY() + 17, "baú: " + chests);
            if (StructureSite.around(plane, box, box.minY() + 1).stream().anyMatch(from -> StructureSite.reaches(StructureSite.walk(plane, from, box.inflatedBy(1)), chests.getFirst()))) climbable++;
            else last = box.toString();
        }
        helper.assertTrue(climbable == 20, "só se sobe em " + climbable + ", falha em " + last);
        helper.runAfterDelay(20, () -> {
            for (var start : all) helper.assertTrue(StructureSite.entities(plane, start, WindmillSails.class).size() == 1, "sem pás em " + start.getBoundingBox());
            for (var start : all) StructureSite.release(plane, start);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void pasIntocaveis(GameTestHelper helper) {
        var level = helper.getLevel();
        var sails = SomniumEntities.WINDMILL_SAILS.create(level, EntitySpawnReason.COMMAND);
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 3, 3.5));
        sails.setPos(at);
        level.addFreshEntity(sails);
        helper.assertTrue(!sails.isPickable() && !sails.isPushable() && !sails.canBeCollidedWith(null) && sails.getPistonPushReaction() == PushReaction.IGNORE_ENTITY, "as pás atrapalham");
        sails.hurtServer(level, level.damageSources().generic(), 100);
        sails.setDeltaMovement(1, 1, 1);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(sails.isAlive() && sails.position().equals(at), "as pás saíram do lugar: " + sails.position());
            sails.kill(level);
            helper.assertTrue(sails.isRemoved(), "o comando kill não remove");
            helper.succeed();
        });
    }

    @GameTest
    public void custo(GameTestHelper helper) {
        var level = helper.getLevel();
        var all = new WindmillSails[40];
        for (int i = 0; i < 40; i++) all[i] = SomniumEntities.WINDMILL_SAILS.create(level, EntitySpawnReason.COMMAND);
        long start = System.nanoTime();
        for (int t = 0; t < 1000; t++) for (var sails : all) sails.tick();
        double ms = (System.nanoTime() - start) / 1e9;
        helper.assertTrue(ms < 0.1, "40 pás: " + ms + " ms por tick");
        helper.succeed();
    }
}
