package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** A Torre em seis mundos de sementes diferentes, e o mapa do Labirinto. Demora; não faz parte da suíte. */
public class DawnWorldsMeasure implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        for (int i = 1; i <= 6; i++) {
            String seed = "alvorada" + i;
            boolean maps = i == 1;
            try (var world = context.worldBuilder().adjustSettings(settings -> {
                settings.setGenerateStructures(true);
                settings.setSeed(seed);
            }).create()) {
                world.getServer().runOnServer(server -> check(server.getLevel(Somnium.INSOMNIA_PLANE), seed, maps));
            }
        }
    }

    private static void check(ServerLevel plane, String seed, boolean maps) {
        var kind = StructureSite.structure(plane, "dawn_tower");
        var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(kind), BlockPos.ZERO, 100, false);
        var start = plane.getChunk(found.getFirst()).getStartForStructure(kind.value());
        var island = (ManorIslandPiece) start.getPieces().getFirst();
        var box = start.getBoundingBox();
        for (ChunkPos chunk : StructureSite.chunks(start)) plane.getChunk(chunk.x(), chunk.z());
        int holes = 0, dirt = 0, others = 0;
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            if (Math.hypot(x, z) > 14) continue;
            if (!plane.getBlockState(at(island, x, -1, z)).isSolid()) holes++;
            for (int y = 1; y < 56; y++) {
                var state = plane.getBlockState(at(island, x, y, z));
                if (state.is(SomniumBlocks.DREAM_STONE) || state.is(SomniumBlocks.DREAM_DIRT) || state.is(SomniumBlocks.DREAM_GRASS_BLOCK) || state.is(SomniumBlocks.DREAM_LOG) || state.is(SomniumBlocks.DREAM_LEAVES)) dirt++;
            }
        }
        for (ChunkPos chunk : StructureSite.chunks(start)) for (var other : plane.structureManager().startsForStructure(chunk.x(), chunk.z(), structure -> structure != kind.value()))
            if (other.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().intersects(box))) others++;
        boolean reached = StructureSite.walk(plane, at(island, 0, 1, 23), box).contains(at(island, 0, 51, 5));
        System.out.println("MEDE mundo " + seed + " (" + plane.getSeed() + "): torre em " + island.center() + ", vãos " + holes + ", terra ou árvore dentro " + dirt + ", outros lugares por cima " + others + ", chega ao mirante " + reached);
        if (maps) maps(plane);
    }

    private static BlockPos at(ManorIslandPiece island, int x, int y, int z) { return island.center().offset(new BlockPos(x, y, z).rotate(island.door())); }

    private static void maps(ServerLevel plane) {
        var table = plane.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/lavender_maze")));
        int maps = 0, right = 0;
        for (int i = 0; i < 40; i++) {
            var params = new LootParams.Builder(plane).withParameter(LootContextParams.ORIGIN, new Vec3(500, 100, 500)).create(LootContextParamSets.CHEST);
            for (var item : table.getRandomItems(params, 7_919L * i)) {
                if (!item.is(Items.FILLED_MAP)) continue;
                maps++;
                var mark = item.get(DataComponents.MAP_DECORATIONS).decorations().values().iterator().next();
                var start = plane.getChunk((int) mark.x() >> 4, (int) mark.z() >> 4).getStartForStructure(StructureSite.structure(plane, "dawn_tower").value());
                if (start != null) right++;
            }
        }
        System.out.println("MEDE mapas em 40 baús: " + maps + ", marcando uma Torre: " + right);
    }
}
