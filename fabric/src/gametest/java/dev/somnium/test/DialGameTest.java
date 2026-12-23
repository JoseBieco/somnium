package dev.somnium.test;

import java.util.HashMap;
import java.util.Map;

import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.DialPiece;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

public class DialGameTest {
    @GameTest
    public void aneis(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var sets = plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        var placement = (ConcentricRingsStructurePlacement) sets.getValueOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE_SET, dev.somnium.Somnium.id("broken_dial"))).placement();
        for (long seed = 1; seed <= 10; seed++) {
            var generator = plane.getChunkSource().getGenerator();
            var state = ChunkGeneratorStructureState.createForNormal(StructureSite.randomState(plane, seed), seed, generator.getOrigin(StructureSite.randomState(plane, seed)), generator.getBiomeSource(), sets);
            state.ensureStructuresGenerated();
            var rings = state.getRingPositionsFor(placement);
            var near = rings.stream().mapToDouble(c -> Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ())).sorted().toArray();
            helper.assertTrue(rings.size() == 19, rings.size() + " arenas na seed " + seed);
            helper.assertTrue(near[0] >= 1230 && near[2] <= 2850, "primeiro anel de " + near[0] + " a " + near[2] + " na seed " + seed);
        }
        helper.succeed();
    }

    private static StructureStart arena(GameTestHelper helper, int x, int z) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.start(plane, "broken_dial", plane.getChunkSource().randomState(), 5, new ChunkPos(x >> 4, z >> 4));
        helper.assertTrue(start != null, "a arena recusou o lugar");
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        return start;
    }

    private static BlockPos center(StructureStart start) { return ((DialPiece) start.getPieces().getFirst()).center(); }

    @GameTest(maxTicks = 200)
    public void formaELivre(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        // No meio de uma ilha de verdade.
        var island = StructureSite.starts(plane, "forgotten_observatory", plane.getChunkSource().randomState(), 3, 1, 5400, 3).getFirst().getBoundingBox().getCenter();
        var start = arena(helper, island.getX(), island.getZ());
        BlockPos center = center(start);
        helper.assertTrue(center.getY() == 100, "piso em " + center.getY());
        Map<Integer, Integer> pillars = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-28, 0, -28), center.offset(28, 48, 28))) {
            int dx = pos.getX() - center.getX(), dz = pos.getZ() - center.getZ(), up = pos.getY() - center.getY();
            double distance = Math.hypot(dx, dz);
            if (distance > 28) continue;
            var state = plane.getBlockState(pos);
            if (up == 0) { helper.assertTrue(state.is(SomniumBlocks.DIAL_STONE) == distance <= 18, "piso a " + distance + ": " + state); continue; }
            if (state.isAir()) continue;
            helper.assertTrue(state.is(SomniumBlocks.DIAL_STONE) || state.is(SomniumBlocks.WEAVER_ALTAR) || state.is(SomniumBlocks.WEAVER_COCOON), "sobrou " + state + " em " + pos);
            if (state.is(SomniumBlocks.DIAL_STONE)) {
                helper.assertTrue(distance > 13 && distance < 17.5, "pilar a " + distance);
                pillars.merge(dx * 100 + dz, 1, Integer::sum);
            }
        }
        helper.assertTrue(pillars.size() == 48 && pillars.values().stream().allMatch(h -> h >= 4 && h <= 7) && pillars.values().stream().distinct().count() > 1, "colunas de pilar: " + pillars.values());
        helper.assertTrue(plane.getBlockState(center.above()).is(SomniumBlocks.WEAVER_ALTAR), "sem altar");
        for (int y = 2; y < 6; y++) helper.assertTrue(plane.getBlockState(center.above(y)).isAir(), "casulo baixo demais");
        helper.assertTrue(plane.getBlockState(center.above(6)).is(SomniumBlocks.WEAVER_COCOON) && plane.getBlockState(center.above(11)).is(SomniumBlocks.WEAVER_COCOON), "sem casulo");

        // O canto da caixa pode ter nuvem do próprio terreno; dentro do raio só as seis ilhas.
        var clouds = StructureSite.find(plane, start, SomniumBlocks.DENSE_CLOUD).stream().filter(p -> Math.hypot(p.getX() - center.getX(), p.getZ() - center.getZ()) <= 28).toList();
        helper.assertTrue(clouds.size() == 96 && clouds.stream().allMatch(p -> p.getY() == 94), clouds.size() + " blocos de nuvem");
        // Ninguém hostil nasce sozinho dentro dela. A busca do jogo depende das referências, que o servidor de teste não cria.
        var override = start.getStructure().spawnOverrides().get(MobCategory.MONSTER);
        helper.assertTrue(override != null && override.spawns().isEmpty() && override.boundingBox() == net.minecraft.world.level.levelgen.structure.StructureSpawnOverride.BoundingBoxType.STRUCTURE, "hostis nasceriam na arena");
        helper.runAfterDelay(20, () -> {
            var drafts = StructureSite.entities(plane, start, Updraft.class);
            helper.assertTrue(drafts.size() == 6 && drafts.stream().allMatch(d -> d.shouldBeSaved() && d.getY() == 95), drafts.size() + " correntes");
            for (var draft : drafts) {
                double distance = Math.hypot(draft.getX() - center.getX() - .5, draft.getZ() - center.getZ() - .5);
                helper.assertTrue(distance > 18.5 + Updraft.RADIUS - .6 && plane.getBlockState(draft.blockPosition().below()).is(SomniumBlocks.DENSE_CLOUD), "corrente a " + distance);
            }
            StructureSite.release(plane, start);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void indestrutivel(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = arena(helper, 5900, -5900);
        BlockPos center = center(start);
        for (Block block : new Block[] {SomniumBlocks.DIAL_STONE, SomniumBlocks.WEAVER_ALTAR, SomniumBlocks.WEAVER_COCOON}) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(state.getDestroySpeed(plane, center) < 0 && state.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE) && state.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE), block + " quebra");
            helper.assertTrue(!PistonBaseBlock.isPushable(state, plane, center, Direction.UP, true, Direction.UP), block + " é empurrado");
            helper.assertTrue(block.asItem() == net.minecraft.world.item.Items.AIR, block + " tem item");
        }
        var before = StructureSite.find(plane, start, s -> s.is(SomniumBlocks.DIAL_STONE) || s.is(SomniumBlocks.WEAVER_ALTAR) || s.is(SomniumBlocks.WEAVER_COCOON));
        plane.setBlock(center.offset(4, 1, 4), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        for (int x : new int[] {0, 5, 14}) plane.explode(null, center.getX() + x, center.getY() + 1.5, center.getZ() + 3, 10, Level.ExplosionInteraction.BLOCK);
        helper.assertTrue(plane.getBlockState(center.offset(4, 1, 4)).isAir(), "a explosão nem chegou a quebrar tábua");
        for (BlockPos pos : before) helper.assertTrue(!plane.getBlockState(pos).isAir(), "sumiu " + pos);
        StructureSite.release(plane, start);
        helper.succeed();
    }

    /** A arena e a Torre são as últimas a nascer: o que viesse depois encheria de Névoa ou de Areia o espaço que elas abrem. */
    @GameTest
    public void nadaVemDepois(GameTestHelper helper) {
        var registries = StructureSite.plane(helper).registryAccess();
        int last = net.minecraft.world.level.levelgen.GenerationStep.Decoration.TOP_LAYER_MODIFICATION.ordinal();
        for (String name : java.util.List.of("broken_dial", "inverted_pendulum_tower")) {
            var structure = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getValueOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, dev.somnium.Somnium.id(name)));
            helper.assertTrue(structure.step().ordinal() == last, name + " nasce antes da vegetação");
        }
        for (String name : java.util.List.of("broken_clock_abyss", "paralysis_forest", "cloudgrove", "spectral_lavender_fields")) {
            var features = registries.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getValueOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, dev.somnium.Somnium.id(name))).getGenerationSettings().features();
            helper.assertTrue(features.size() <= last || features.get(last).size() == 0, name + " gera algo depois das estruturas");
        }
        helper.succeed();
    }
}
