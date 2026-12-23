package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;

public class ObservatoryGameTest {
    /** Ao menos cinco por mundo, pela mesma conta que o jogo faz para cada chunk. */
    @GameTest(maxTicks = 200)
    public void faixa(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var sets = plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        var placement = sets.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Somnium.id("forgotten_observatory"))).placement();
        var generator = plane.getChunkSource().getGenerator();
        for (long seed = 1; seed <= 10; seed++) {
            var random = StructureSite.randomState(plane, seed);
            var state = ChunkGeneratorStructureState.createForNormal(random, seed, generator.getOrigin(random), generator.getBiomeSource(), sets);
            int found = 0;
            for (int x = -80; x <= 80 && found < 5; x++) for (int z = -80; z <= 80 && found < 5; z++) {
                if (!placement.isStructureChunk(state, x, z)) continue;
                var start = StructureSite.start(plane, "forgotten_observatory", random, seed, new ChunkPos(x, z));
                if (start == null) continue;
                var center = start.getBoundingBox().getCenter();
                double distance = Math.hypot(center.getX(), center.getZ());
                helper.assertTrue(distance >= 600 && distance <= 1200, "a " + distance + " na seed " + seed);
                found++;
            }
            helper.assertTrue(found == 5, "só " + found + " na seed " + seed);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void metades(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, "forgotten_observatory", plane.getSeed(), 0, 10)) {
            var box = start.getBoundingBox();
            var chests = StructureSite.find(plane, start, Blocks.CHEST);
            helper.assertTrue(chests.size() == 1 && StructureSite.hasLoot(plane, chests.getFirst(), "forgotten_observatory"), "baú: " + chests);
            // Só o que está sobre o piso: o terreno em volta pode ter os dois.
            var middle = box.getCenter();
            var dream = StructureSite.find(plane, start, s -> s.is(SomniumBlocks.DREAM_WOOL) || s.is(SomniumBlocks.DREAM_PLANKS));
            var night = StructureSite.find(plane, start, SomniumBlocks.INSOMNIA_BRICKS);
            double dx = dream.stream().mapToInt(p -> p.getX() - middle.getX()).average().orElse(0) - night.stream().mapToInt(p -> p.getX() - middle.getX()).average().orElse(0);
            double dz = dream.stream().mapToInt(p -> p.getZ() - middle.getZ()).average().orElse(0) - night.stream().mapToInt(p -> p.getZ() - middle.getZ()).average().orElse(0);
            helper.assertTrue(Math.hypot(dx, dz) > 6, "as metades se misturam: " + dx + ", " + dz);
            helper.assertTrue(!StructureSite.find(plane, start, SomniumBlocks.SPECTRAL_LAVENDER).isEmpty(), "sem lavanda");
            helper.assertTrue(StructureSite.around(plane, box, box.minY() + 1).stream().anyMatch(from -> StructureSite.reaches(StructureSite.walk(plane, from, box.inflatedBy(1)), chests.getFirst())), "baú fora de alcance em " + box);
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }
}
