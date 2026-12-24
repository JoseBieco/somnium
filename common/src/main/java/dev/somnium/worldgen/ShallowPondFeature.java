package dev.somnium.worldgen;

import com.mojang.serialization.MapCodec;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Lago de 1 bloco de profundidade. O lago do jogo escava até 4 e vazaria por baixo de uma ilha fina. */
public record ShallowPondFeature() implements Feature {
    public static final MapCodec<ShallowPondFeature> CODEC = MapCodec.unit(new ShallowPondFeature());
    private static final int MARGIN = 2;

    @Override
    public MapCodec<ShallowPondFeature> codec() { return CODEC; }

    /** {@code origin} é o primeiro bloco livre acima do chão. */
    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (BuiltGround.near(level, origin, 7)) return false;
        int radius = random.nextIntBetweenInclusive(3, 5), reach = radius + MARGIN;
        BlockPos surface = origin.below();
        for (BlockPos pos : BlockPos.betweenClosed(surface.offset(-reach, 0, -reach), surface.offset(reach, 0, reach))) {
            if (Math.hypot(pos.getX() - surface.getX(), pos.getZ() - surface.getZ()) > reach) continue;
            if (!level.getBlockState(pos).is(SomniumBlocks.DREAM_GRASS_BLOCK) || !level.getBlockState(pos.above()).isAir()
                || !level.getBlockState(pos.below()).isSolidRender() || !level.getBlockState(pos.below(2)).isSolidRender()) return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(surface.offset(-radius, 0, -radius), surface.offset(radius, 0, radius))) {
            if (Math.hypot(pos.getX() - surface.getX(), pos.getZ() - surface.getZ()) <= radius) level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
