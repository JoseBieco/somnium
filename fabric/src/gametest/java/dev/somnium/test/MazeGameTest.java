package dev.somnium.test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.MazeLayout;
import dev.somnium.worldgen.structure.MazePiece;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public class MazeGameTest {
    private static final String ID = "lavender_maze";

    private static MazePiece piece(StructureStart start) { return (MazePiece) start.getPieces().getFirst(); }

    private static BlockPos chest(GameTestHelper helper, StructureStart start) {
        var plane = StructureSite.plane(helper);
        BlockPos chest = piece(start).floor(MazeLayout.CENTER, MazeLayout.CENTER).above();
        helper.assertTrue(StructureSite.hasLoot(plane, chest, ID) && StructureSite.find(plane, start, Blocks.CHEST).size() == 1, "sem baú no centro: " + plane.getBlockState(chest));
        return chest;
    }

    /** Da porta ao baú, sem nunca subir nas paredes. */
    private static void solvable(GameTestHelper helper, StructureStart start) {
        var plane = StructureSite.plane(helper);
        var box = start.getBoundingBox();
        var walked = StructureSite.walk(plane, piece(start).floor(MazeLayout.ENTRANCE, MazeLayout.SIZE - 1).above(), box);
        helper.assertTrue(StructureSite.reaches(walked, chest(helper, start)), "sem caminho até o baú em " + box);
        helper.assertTrue(walked.stream().allMatch(pos -> pos.getY() <= box.minY() + 2), "dá para andar por cima das paredes em " + box);
    }

    @GameTest(maxTicks = 400)
    public void alcanca(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            solvable(helper, start);
            var outside = new HashSet<BlockPos>();
            var box = start.getBoundingBox();
            for (BlockPos from : StructureSite.around(plane, box, box.minY() + 1)) if (!outside.contains(from)) outside.addAll(StructureSite.walk(plane, from, box.inflatedBy(1)));
            helper.assertTrue(StructureSite.reaches(outside, chest(helper, start)), "de fora não se entra em " + box);
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void paredesELavanda(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.build(helper, ID, 4);
        var layout = MazeLayout.generate(piece(start).createTag(StructurePieceSerializationContext.fromLevel(plane)).getLongOr("Seed", 0));
        for (int x = 0; x < MazeLayout.SIZE; x++) for (int z = 0; z < MazeLayout.SIZE; z++) {
            BlockPos floor = piece(start).floor(x, z);
            helper.assertTrue(plane.getBlockState(floor).is(SomniumBlocks.DREAM_GRASS_BLOCK), "piso: " + plane.getBlockState(floor));
            for (int y = 1; y <= MazePiece.WALL; y++) {
                BlockState state = plane.getBlockState(floor.above(y));
                if (state.is(SomniumBlocks.DREAM_LOG)) continue;
                helper.assertTrue(state.is(SomniumBlocks.DREAM_LEAVES) == layout.isWall(x, z), "parede errada em " + x + ", " + z);
                helper.assertTrue(!layout.isWall(x, z) || state.getValue(LeavesBlock.PERSISTENT), "a folha cairia em " + x + ", " + z);
            }
        }
        var lavender = StructureSite.find(plane, start, SomniumBlocks.SPECTRAL_LAVENDER);
        helper.assertTrue(lavender.size() > 20 && lavender.stream().allMatch(pos -> plane.getBlockState(pos).canSurvive(plane, pos)), lavender.size() + " Lavandas");
        StructureSite.release(plane, start);
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void relevoAlto(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.starts(plane, ID, plane.getChunkSource().randomState(), plane.getSeed(), 7, StructureSite.region(ID), 7).getLast();
        PlacesGameTest.bury(plane, start);
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        solvable(helper, start);
        helper.assertTrue(StructureSite.find(plane, start, Blocks.DIRT).isEmpty(), "terra dentro do Labirinto");
        StructureSite.release(plane, start);
        helper.succeed();
    }

    private static Map<BlockPos, BlockState> blocks(ServerLevel plane, StructureStart start) {
        var all = new HashMap<BlockPos, BlockState>();
        for (BlockPos pos : StructureSite.find(plane, start, state -> true)) all.put(pos, plane.getBlockState(pos));
        return all;
    }

    /** Salvo pela metade e retomado, fica igual ao feito de uma vez. */
    @GameTest(maxTicks = 400)
    public void retoma(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var context = StructurePieceSerializationContext.fromLevel(plane);
        var start = StructureSite.build(helper, ID, 9);
        var expected = blocks(plane, start);
        expected.keySet().forEach(pos -> plane.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
        var chunks = StructureSite.chunks(start);
        for (var chunk : chunks.subList(0, 2)) StructureSite.place(plane, start, chunk);
        var loaded = StructureStart.load(context, start.createTag(context, start.getChunkPos()), 0, start.getStructure());
        for (var chunk : chunks.subList(2, chunks.size())) StructureSite.place(plane, loaded, chunk);
        helper.assertTrue(expected.equals(blocks(plane, loaded)), "a metade retomada é diferente");
        StructureSite.release(plane, loaded);
        helper.succeed();
    }
}
