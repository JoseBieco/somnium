package dev.somnium.test;

import java.util.HashSet;

import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.CryptPiece;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

public class CryptGameTest {
    private static CryptPiece piece(StructureStart start) { return (CryptPiece) start.getPieces().getFirst(); }

    @GameTest(maxTicks = 600)
    public void vinteEPercurso(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = StructureSite.build(helper, "paralysis_crypt", plane.getSeed(), 0, 20);
        for (var start : all) {
            var box = start.getBoundingBox();
            var layout = piece(start).layout();
            helper.assertTrue(box.getXSpan() == 40 && box.getZSpan() == 40, "tamanho " + box);
            // O Rosto: um marco que a névoa não esconde, bem acima do teto.
            long eyes = StructureSite.find(plane, start, Blocks.PEARLESCENT_FROGLIGHT).stream().filter(p -> p.getY() >= box.minY() + 5 + 8).count();
            helper.assertTrue(start.getPieces().size() == 2 && eyes >= 20 && box.getYSpan() >= 38, "sem rosto: " + eyes + " luzes em " + box);
            var chests = StructureSite.find(plane, start, Blocks.CHEST);
            helper.assertTrue(chests.size() == 4 && chests.stream().allMatch(c -> StructureSite.hasLoot(plane, c, "paralysis_crypt")), "baús: " + chests);
            helper.assertTrue(StructureSite.find(plane, start, SomniumBlocks.SOLID_MIST).stream().filter(p -> p.getY() < box.minY() + 4).count() == layout.mist().size() * 3, "névoa cortada em " + box);
            for (var plant : new net.minecraft.world.level.block.Block[] {SomniumBlocks.PALE_FINGERS, SomniumBlocks.SLEEPLESS_EYE})
                for (BlockPos pos : StructureSite.find(plane, start, plant)) helper.assertTrue(plane.getBlockState(pos).canSurvive(plane, pos), plant + " solta em " + pos);
            // Da borda da base até cada baú, e de cada baú até a borda.
            var walked = new HashSet<BlockPos>();
            for (BlockPos from : StructureSite.around(plane, box, box.minY() + 5)) if (!walked.contains(from)) walked.addAll(StructureSite.walk(plane, from, box.inflatedBy(1)));
            for (BlockPos chest : chests) {
                helper.assertTrue(StructureSite.reaches(walked, chest), "baú " + chest + " fora de alcance em " + box);
                BlockPos beside = walked.stream().filter(p -> p.distManhattan(chest) == 1).findFirst().orElseThrow();
                helper.assertTrue(StructureSite.walk(plane, beside, box.inflatedBy(1)).stream().anyMatch(p -> !box.isInside(p)), "não se volta do baú " + chest + " em " + box);
            }
        }
        helper.runAfterDelay(5, () -> {
            for (var start : all) {
                var layout = piece(start).layout();
                var sentinels = StructureSite.entities(plane, start, ParalysisSentinel.class);
                var crawlers = StructureSite.entities(plane, start, CrawlingPhantom.class);
                helper.assertTrue(sentinels.size() == layout.sentinels().size() && crawlers.size() == layout.crawlers().size(), sentinels.size() + " Sentinelas e " + crawlers.size() + " Rastejantes em " + start.getBoundingBox());
                for (Mob mob : sentinels) helper.assertTrue(mob.isPersistenceRequired() && plane.noCollision(mob), "Sentinela presa em " + mob.position());
                for (Mob mob : crawlers) helper.assertTrue(mob.isPersistenceRequired() && plane.noCollision(mob), "Rastejante preso em " + mob.position());
                StructureSite.release(plane, start);
            }
            helper.succeed();
        });
    }

    /** A geração já aconteceu: nada recria os mobs, e o nascimento natural está desligado lá dentro. */
    @GameTest(maxTicks = 100)
    public void naoVoltam(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var structure = StructureSite.structure(plane, "paralysis_crypt").value();
        var override = structure.spawnOverrides().get(MobCategory.MONSTER);
        helper.assertTrue(override != null && override.spawns().isEmpty() && override.boundingBox() == StructureSpawnOverride.BoundingBoxType.PIECE, "hostis nasceriam na Cripta");
        helper.succeed();
    }

    @GameTest(maxTicks = 500)
    public void lavanda(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.build(helper, "paralysis_crypt", 22);
        var piece = piece(start);
        // Um lugar do corredor sem Rastejante perto: a parede não deixaria sair quem já estivesse no raio.
        var layout = piece.layout();
        var at = java.util.stream.IntStream.range(0, 40 * 40).mapToObj(i -> new dev.somnium.worldgen.structure.CryptLayout.Spot(i / 40, i % 40))
            .filter(p -> !layout.isWall(p.x(), p.z()) && !layout.mist().contains(p) && plane.getBlockState(piece.feet(p)).isAir())
            .filter(p -> layout.crawlers().stream().allMatch(c -> Math.hypot(c.x() - p.x(), c.z() - p.z()) > 10))
            .min(java.util.Comparator.comparingDouble(p -> layout.crawlers().stream().mapToDouble(c -> Math.hypot(c.x() - p.x(), c.z() - p.z())).min().orElse(99))).orElseThrow();
        BlockPos flower = piece.feet(at);
        plane.setBlock(flower.below(), SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
        plane.setBlock(flower, SomniumBlocks.SPECTRAL_LAVENDER.defaultBlockState(), 2);
        int[] tick = {0};
        double[] closest = {99};
        helper.onEachTick(() -> {
            for (var crawler : StructureSite.entities(plane, start, CrawlingPhantom.class)) closest[0] = Math.min(closest[0], crawler.position().distanceTo(Vec3.atCenterOf(flower)));
            if (++tick[0] < 400) return;
            StructureSite.release(plane, start);
            helper.assertTrue(closest[0] >= 7.9, "um Rastejante chegou a " + closest[0]);
            helper.succeed();
        });
    }
}
