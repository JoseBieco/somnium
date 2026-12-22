package dev.somnium.worldgen;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Faixa de Névoa do lado do Pesadelo, onde ele encosta no Sonho. Percorre as 256 colunas do chunk de {@code origin}. */
public record MistBandFeature() implements Feature {
    public static final MapCodec<MistBandFeature> CODEC = MapCodec.unit(new MistBandFeature());
    private static final int WIDTH = 6;
    private static final int HEIGHT = 4;

    @Override
    public MapCodec<MistBandFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean placed = false;
        int minX = origin.getX() & ~15, minZ = origin.getZ() & ~15;
        for (int x = minX; x < minX + 16; x++) for (int z = minZ; z < minZ + 16; z++) {
            BlockPos above = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
            if (above.getY() <= level.getMinY() || !nightmare(level, above) || !nearDream(level, above)) continue;
            for (int y = 0; y < HEIGHT; y++) {
                BlockPos pos = above.above(y);
                if (!level.getBlockState(pos).isAir()) continue;
                level.setBlock(pos, SomniumBlocks.SOLID_MIST.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed = true;
            }
        }
        return placed;
    }

    private static boolean nearDream(WorldGenLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) if (!nightmare(level, pos.relative(side, WIDTH))) return true;
        return false;
    }

    private static boolean nightmare(WorldGenLevel level, BlockPos pos) { return level.getBiome(pos).is(Somnium.NIGHTMARE); }
}
