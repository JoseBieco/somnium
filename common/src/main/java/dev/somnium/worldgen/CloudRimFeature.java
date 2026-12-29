package dev.somnium.worldgen;

import com.mojang.serialization.MapCodec;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.ManorStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Borda de Nuvem Densa em volta das ilhas do Sonho. Percorre as 256 colunas do chunk de {@code origin}. */
public record CloudRimFeature() implements Feature {
    public static final MapCodec<CloudRimFeature> CODEC = MapCodec.unit(new CloudRimFeature());
    private static final int CLIFF = 8;

    @Override
    public MapCodec<CloudRimFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean placed = false;
        int minX = origin.getX() & ~15, minZ = origin.getZ() & ~15;
        for (int x = minX; x < minX + 16; x++) for (int z = minZ; z < minZ + 16; z++) {
            BlockPos surface = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
            if (!level.getBlockState(surface).is(SomniumBlocks.DREAM_GRASS_BLOCK)) continue;
            // Largura de 1 a 3 que varia devagar, para a borda ficar ondulada em vez de serrilhada.
            int width = 2 + (int) Math.round(Math.sin(x * 0.35) * Math.cos(z * 0.35) * 1.4);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!dropsAway(level, surface.relative(side))) continue;
                // Um lugar com ilha própria já limpou o espaço dele, e a nuvem do chunk vizinho chegaria depois.
                if (BuiltGround.near(level, surface, 3, structure -> structure instanceof ManorStructure)) break;
                // Começa sob a própria borda: onde a ilha tem 1 bloco de espessura, a nuvem encostaria só pela quina.
                for (int i = level.getBlockState(surface.below()).isAir() ? 0 : 1; i <= width; i++) {
                    BlockPos pos = surface.below().relative(side, i);
                    if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) break;
                    level.setBlock(pos, SomniumBlocks.DENSE_CLOUD.defaultBlockState(), Block.UPDATE_CLIENTS);
                    placed = true;
                }
            }
        }
        return placed;
    }

    /** A nuvem de uma coluna vizinha já processada não conta como chão. */
    private static boolean dropsAway(WorldGenLevel level, BlockPos beside) {
        for (int down = 0; down <= CLIFF; down++) {
            BlockState state = level.getBlockState(beside.below(down));
            if (!state.isAir() && !state.is(SomniumBlocks.DENSE_CLOUD)) return false;
        }
        return true;
    }
}
