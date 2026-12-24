package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import dev.somnium.worldgen.structure.ManorStructure;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Seis mundos de sementes diferentes, com o relevo e os outros lugares de cada um. Demora; não faz parte da suíte. */
public class ManorWorldsMeasure implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        for (int i = 1; i <= 6; i++) {
            String seed = "casarao" + i;
            try (var world = context.worldBuilder().adjustSettings(settings -> {
                settings.setGenerateStructures(true);
                settings.setSeed(seed);
            }).create()) {
                world.getServer().runOnServer(server -> check(server.getLevel(Somnium.INSOMNIA_PLANE), seed));
            }
        }
    }

    private static void check(ServerLevel plane, String seed) {
        var manor = StructureSite.structure(plane, "wardrobe_manor");
        var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(manor), BlockPos.ZERO, 100, false);
        var start = plane.getChunk(found.getFirst()).getStartForStructure(manor.value());
        var house = (ManorIslandPiece) start.getPieces().getFirst();
        var box = start.getBoundingBox();
        for (ChunkPos chunk : StructureSite.chunks(start)) plane.getChunk(chunk.x(), chunk.z());
        int holes = 0, dirt = 0, others = 0;
        for (int x = 9; x <= 39; x++) for (int z = 7; z <= 37; z++) {
            if (!plane.getBlockState(ManorStructure.at(house.center(), house.door(), x, -1, z)).isSolid()) holes++;
            for (int y = 1; y < 34; y++) {
                var state = plane.getBlockState(ManorStructure.at(house.center(), house.door(), x, y, z));
                if (state.is(SomniumBlocks.INSOMNIA_STONE) || state.is(SomniumBlocks.PARALYSIS_LOG) || state.is(SomniumBlocks.PARALYSIS_BRANCH)) dirt++;
            }
        }
        for (ChunkPos chunk : StructureSite.chunks(start)) for (var other : plane.structureManager().startsForStructure(chunk.x(), chunk.z(), structure -> structure != manor.value()))
            if (other.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().intersects(box))) others++;
        var walked = StructureSite.walk(plane, ManorStructure.at(house.center(), house.door(), 31, 1, 66), box);
        boolean reached = walked.contains(ManorStructure.at(house.center(), house.door(), 24, 19, 24));
        System.out.println("MEDE mundo " + seed + " (" + plane.getSeed() + "): casa em " + house.center() + ", vãos " + holes + ", terra ou árvore dentro " + dirt + ", outros lugares por cima " + others + ", chega ao Quarto " + reached);
    }
}
