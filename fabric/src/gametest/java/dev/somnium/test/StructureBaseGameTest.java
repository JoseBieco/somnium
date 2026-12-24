package dev.somnium.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.JsonOps;
import dev.somnium.entity.MistRam;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.IslandSite;
import dev.somnium.worldgen.structure.IslandTemplatePiece;
import dev.somnium.worldgen.structure.RadialSpreadPlacement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

public class StructureBaseGameTest {
    private static final String MARKER = "somnium-test:marker";
    private static final Identifier MODEL = Identifier.parse(MARKER);

    @GameTest
    public void chao(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var generator = plane.getChunkSource().getGenerator();
        for (long seed = 1; seed <= 4; seed++) {
            var state = StructureSite.randomState(plane, seed);
            for (var start : StructureSite.starts(plane, MARKER, state, seed, 50, 200, 5)) {
                var box = start.getBoundingBox();
                int land = 0, min = 999, max = 0;
                for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    int y = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, plane, state);
                    if (y <= 64) continue;
                    land++;
                    min = Math.min(min, y);
                    max = Math.max(max, y);
                }
                helper.assertTrue(land >= 73, "só " + land + " de 81 colunas com chão em " + box);
                helper.assertTrue(max - min <= 7, "desnível de " + (max - min) + " em " + box);
                helper.assertTrue(box.minY() > 40 && box.minY() >= min && box.minY() <= max, "piso em " + box.minY());
            }
        }
        helper.succeed();
    }

    @GameTest
    public void centroLivre(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        int near = 0;
        for (long seed = 1; seed <= 20; seed++) {
            var state = StructureSite.randomState(plane, seed);
            for (int x = -6; x <= 6; x += 2) for (int z = -6; z <= 6; z += 2) {
                var start = StructureSite.start(plane, MARKER, state, seed, new ChunkPos(x, z));
                if (start == null) continue;
                near++;
                var box = start.getBoundingBox();
                double dx = Math.max(0, Math.max(box.minX(), -box.maxX())), dz = Math.max(0, Math.max(box.minZ(), -box.maxZ()));
                helper.assertTrue(Math.hypot(dx, dz) >= IslandSite.CENTER_GAP - 3, "a " + Math.hypot(dx, dz) + " do centro");
            }
        }
        helper.assertTrue(near > 100, "só " + near + " candidatos perto");
        helper.succeed();
    }

    private static RadialSpreadPlacement radial() {
        return new RadialSpreadPlacement(new Vec3i(8, 0, 8), AbstractSpreadingStructurePlacement.FrequencyReductionMethod.DEFAULT, 1, 77, Optional.empty(), 24, 8, 600, 1200, List.of());
    }

    @GameTest
    public void raio(GameTestHelper helper) {
        var placement = radial();
        int inside = 0;
        for (int x = -50; x < 50; x++) for (int z = -50; z < 50; z++) {
            double distance = Math.hypot(x * 16 + 8, z * 16 + 8);
            boolean allowed = placement.applyAdditionalChunkRestrictions(x, z, 5);
            helper.assertTrue(allowed == (distance >= 600 && distance <= 1200), "chunk a " + distance + ": " + allowed);
            if (allowed) inside++;
        }
        helper.assertTrue(inside > 1000, "só " + inside);
        helper.succeed();
    }

    @GameTest
    public void idaEVolta(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var ops = plane.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var json = StructurePlacement.CODEC.encodeStart(ops, radial()).getOrThrow();
        var back = StructurePlacement.CODEC.parse(ops, json).getOrThrow();
        helper.assertTrue(back instanceof RadialSpreadPlacement && json.equals(StructurePlacement.CODEC.encodeStart(ops, back).getOrThrow()) && json.toString().contains("1200"), "distribuição: " + json);
        var structure = StructureSite.structure(plane, MARKER).value();
        var written = Structure.DIRECT_CODEC.encodeStart(ops, structure).getOrThrow();
        var read = Structure.DIRECT_CODEC.parse(ops, written).getOrThrow();
        helper.assertTrue(written.equals(Structure.DIRECT_CODEC.encodeStart(ops, read).getOrThrow()) && written.toString().contains("somnium-test:marker"), "estrutura: " + written);
        helper.succeed();
    }

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation rotation) {
        var piece = new IslandTemplatePiece(plane.getStructureTemplateManager(), MODEL, center, rotation, true);
        return new StructureStart(StructureSite.structure(plane, MARKER).value(), ChunkPos.containing(center), 0, new PiecesContainer(List.of(piece)));
    }

    /** No canto de 4 chunks, em qualquer ordem e giro. */
    @GameTest(maxTicks = 100)
    public void umaVezSo(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var starts = new StructureStart[4];
        for (int i = 0; i < 4; i++) {
            starts[i] = fake(plane, new BlockPos(4000 + i * 64, 220, -2000), Rotation.values()[i]);
            var chunks = StructureSite.chunks(starts[i]);
            helper.assertTrue(chunks.size() == 4, chunks.size() + " chunks");
            for (var chunk : i % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, starts[i], chunk);
        }
        helper.runAfterDelay(20, () -> {
            for (var start : starts) {
                int chests = StructureSite.find(plane, start, Blocks.CHEST).size(), mobs = StructureSite.entities(plane, start, MistRam.class).size();
                helper.assertTrue(chests == 4 && mobs == 4, chests + " baús e " + mobs + " mobs");
                helper.assertTrue(StructureSite.entities(plane, start, MistRam.class).stream().allMatch(MistRam::isPersistenceRequired), "mob some com a distância");
                helper.assertTrue(StructureSite.find(plane, start, SomniumBlocks.DREAM_PLANKS).size() == 81, "piso cortado");
                StructureSite.release(plane, start);
            }
            helper.succeed();
        });
    }

    private static Map<BlockPos, BlockState> blocks(ServerLevel plane, BoundingBox box) {
        var all = new HashMap<BlockPos, BlockState>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY() - 6, box.minZ(), box.maxX(), box.maxY(), box.maxZ())) all.put(pos.immutable(), plane.getBlockState(pos));
        return all;
    }

    @GameTest
    public void retoma(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var context = StructurePieceSerializationContext.fromLevel(plane);
        var whole = fake(plane, new BlockPos(4320, 220, -2000), Rotation.CLOCKWISE_90);
        for (var chunk : StructureSite.chunks(whole)) StructureSite.place(plane, whole, chunk);
        var expected = blocks(plane, whole.getBoundingBox());
        // No mesmo lugar: a fundação depende do bioma e da posição.
        expected.keySet().forEach(pos -> plane.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
        var first = fake(plane, new BlockPos(4320, 220, -2000), Rotation.CLOCKWISE_90);
        var chunks = StructureSite.chunks(first);
        for (var chunk : chunks.subList(0, 2)) StructureSite.place(plane, first, chunk);
        var tag = first.createTag(context, first.getChunkPos());
        tag.putString("id", "somnium-test:marker");
        var loaded = StructureStart.load(context, tag, 0, first.getStructure());
        for (var chunk : chunks.subList(2, 4)) StructureSite.place(plane, loaded, chunk);
        helper.assertTrue(expected.equals(blocks(plane, loaded.getBoundingBox())), "a metade retomada é diferente");
        StructureSite.release(plane, loaded);
        helper.succeed();
    }

    @GameTest
    public void fundacao(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (boolean nightmare : new boolean[] {false, true}) {
            var area = NightmareBlocksGameTest.chunks(plane, 1, nightmare ? 2400 : 300, nightmare ? NightmareBlocksGameTest.NIGHTMARE : NightmareBlocksGameTest.NIGHTMARE.negate()).getFirst();
            BlockPos center = new BlockPos(area.getMinBlockX() + 8, 230, area.getMinBlockZ() + 8);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -9, -4), center.offset(0, -9, 4))) plane.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            var start = fake(plane, center, Rotation.NONE);
            for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
            var fill = nightmare ? SomniumBlocks.INSOMNIA_STONE : SomniumBlocks.DREAM_STONE;
            for (int d = 1; d < 9; d++) helper.assertTrue(plane.getBlockState(center.offset(-2, -d, 0)).is(fill), "buraco a " + d + " do piso: " + plane.getBlockState(center.offset(-2, -d, 0)));
            helper.assertTrue(plane.getBlockState(center.offset(-2, -9, 0)).is(Blocks.STONE), "passou do relevo");
            helper.assertTrue(plane.getBlockState(center.offset(3, -2, 0)).is(fill) && plane.getBlockState(center.offset(3, -6, 0)).isAir(), "sobre o vazio deveria ter só uma beirada");
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }
}
