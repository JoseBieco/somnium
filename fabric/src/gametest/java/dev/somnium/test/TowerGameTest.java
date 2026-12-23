package dev.somnium.test;

import java.util.HashMap;
import java.util.HashSet;

import dev.somnium.Somnium;
import dev.somnium.entity.DistortedVex;
import dev.somnium.entity.PendulumSpecter;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;

public class TowerGameTest {
    private static final String TOWER = "inverted_pendulum_tower";

    private static BoundingBox floor(StructureStart start, int number) { return start.getPieces().get(number - 1).getBoundingBox(); }

    @GameTest(maxTicks = 800)
    public void vinteDesceESobe(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var starts = StructureSite.starts(plane, TOWER, plane.getChunkSource().randomState(), plane.getSeed(), 20, 4600, 7);
        var generator = plane.getChunkSource().getGenerator();
        // Antes de construir, no relevo puro: 48 livres abaixo da ilha no centro e nos cantos.
        for (var start : starts) {
            var first = floor(start, 1);
            helper.assertTrue(first.getYSpan() == 9 && floor(start, 5).minY() == first.maxY() - 44, "andares em " + first);
            BlockPos center = first.getCenter();
            for (int[] at : new int[][] {{0, 0}, {-7, -7}, {7, 7}, {-7, 7}, {7, -7}}) {
                var column = generator.getBaseColumn(center.getX() + at[0], center.getZ() + at[1], plane, plane.getChunkSource().randomState());
                for (int y = first.maxY() - 8; y > first.maxY() - 48; y--) helper.assertTrue(!column.isSolid(y), "rocha dentro da Torre em " + first);
            }
        }
        for (var start : starts) for (ChunkPos chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        var variants = new HashSet<Object>();
        var sand = new HashMap<StructureStart, Integer>();
        for (var start : starts) {
            var box = start.getBoundingBox();
            for (var piece : start.getPieces()) if (piece instanceof TemplateStructurePiece model) variants.add(model.template());
            var chests = StructureSite.find(plane, start, Blocks.CHEST);
            helper.assertTrue(chests.stream().filter(c -> StructureSite.hasLoot(plane, c, "inverted_tower_floor")).count() == 5 && chests.stream().filter(c -> StructureSite.hasLoot(plane, c, "inverted_tower_final")).count() == 1 && chests.size() == 6, "baús: " + chests);
            for (BlockPos hand : StructureSite.find(plane, start, SomniumBlocks.CLOCK_HAND)) helper.assertTrue(plane.getBlockState(hand).canSurvive(plane, hand), "ponteiro solto em " + hand);
            for (BlockPos rung : StructureSite.find(plane, start, Blocks.LADDER)) helper.assertTrue(plane.getBlockState(rung).canSurvive(plane, rung), "escada solta em " + rung);
            sand.put(start, StructureSite.find(plane, start, SomniumBlocks.TIME_SAND).size());
            // Da superfície até cada baú, e de cada baú de volta à superfície.
            var limits = box.inflatedBy(1);
            var walked = new HashSet<BlockPos>();
            BlockPos mouth = box.getCenter().atY(box.maxY() - 8);
            var rim = new BoundingBox(mouth.getX() - 8, box.minY(), mouth.getZ() - 8, mouth.getX() + 8, box.maxY(), mouth.getZ() + 8);
            for (int y = -6; y <= 3; y += 3) for (BlockPos from : StructureSite.around(plane, rim, mouth.getY() + y)) if (!walked.contains(from)) walked.addAll(StructureSite.walk(plane, from, limits));
            for (BlockPos chest : chests) {
                helper.assertTrue(StructureSite.reaches(walked, chest), walked.size() + " lugares, o mais fundo " + walked.stream().min(java.util.Comparator.comparingInt(BlockPos::getY)) + ", baú " + chest + " fora de alcance em " + box);
                BlockPos beside = walked.stream().filter(p -> p.distManhattan(chest) <= 2).min(java.util.Comparator.comparingInt(p -> p.distManhattan(chest))).orElseThrow();
                helper.assertTrue(StructureSite.walk(plane, beside, limits).stream().anyMatch(p -> p.getY() > mouth.getY() - 7 && Math.max(Math.abs(p.getX() - mouth.getX()), Math.abs(p.getZ() - mouth.getZ())) >= 8), "não se volta do baú " + chest + " em " + box);
            }
        }
        helper.assertTrue(variants.size() == 11, variants.size() + " modelos usados, de 11");
        helper.runAfterDelay(200, () -> {
            for (var start : starts) {
                for (int level = 1; level <= 5; level++) {
                    var box = net.minecraft.world.phys.AABB.of(floor(start, level));
                    int specters = plane.getEntitiesOfClass(PendulumSpecter.class, box).size();
                    helper.assertTrue(specters == (level > 1 ? 1 : 0), specters + " Espectros no andar " + level + " de " + start.getBoundingBox());
                }
                var vexes = StructureSite.entities(plane, start, DistortedVex.class);
                helper.assertTrue(vexes.size() >= 4 && vexes.size() <= 8 && vexes.stream().allMatch(DistortedVex::isPersistenceRequired), vexes.size() + " Vexes");
                helper.assertTrue(StructureSite.find(plane, start, SomniumBlocks.TIME_SAND).size() == sand.get(start), "a areia saiu do lugar em " + start.getBoundingBox());
                // Só dentro da Torre: aqui ela é construída depois da vegetação, e a boca do poço solta as plantas que cobre.
                var inside = net.minecraft.world.phys.AABB.of(floor(start, 1)).minmax(net.minecraft.world.phys.AABB.of(floor(start, 5)));
                var loose = plane.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, inside, e -> e instanceof FallingBlockEntity || (e instanceof ItemEntity item && !item.getItem().is(SomniumBlocks.CLOCK_HAND.asItem())));
                helper.assertTrue(loose.isEmpty(), "solto na Torre: " + loose);
            }
            for (var start : starts) StructureSite.release(plane, start);
            helper.succeed();
        });
    }

    /** Média de ao menos uma a cada 1.500×1.500 blocos de Abismo. */
    @GameTest(maxTicks = 200)
    public void frequencia(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var sets = plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        var placement = sets.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Somnium.id(TOWER))).placement();
        var generator = plane.getChunkSource().getGenerator();
        int towers = 0, abyss = 0, sampled = 0;
        for (long seed = 1; seed <= 5; seed++) {
            var random = StructureSite.randomState(plane, seed);
            var state = ChunkGeneratorStructureState.createForNormal(random, seed, generator.getOrigin(random), generator.getBiomeSource(), sets);
            var sampler = generator.getBiomeSource().createUncachedResolver(random);
            for (int x = -150; x <= 150; x++) for (int z = -150; z <= 150; z++) {
                if (x % 5 == 0 && z % 5 == 0) {
                    sampled++;
                    if (sampler.getNoiseBiome(x * 4, 25, z * 4).is(Somnium.id("broken_clock_abyss"))) abyss++;
                }
                if (placement.isStructureChunk(state, x, z) && StructureSite.start(plane, TOWER, random, seed, new ChunkPos(x, z)) != null) towers++;
            }
        }
        double area = 5.0 * 4816 * 4816 * abyss / sampled, rate = towers / (area / (1500.0 * 1500));
        System.out.println("MEDE torres " + towers + ", " + rate + " por 1500x1500 de Abismo");
        helper.assertTrue(rate >= 1, "só " + rate);
        helper.succeed();
    }
}
