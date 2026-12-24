package dev.somnium.worldgen;

import com.mojang.serialization.MapCodec;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Engrenagem de pedra em pé, com 8 dentes, apoiada no chão logo abaixo de {@code origin}. */
public record GiantGearFeature() implements Feature {
    public static final MapCodec<GiantGearFeature> CODEC = MapCodec.unit(new GiantGearFeature());

    @Override
    public MapCodec<GiantGearFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (BuiltGround.near(level, origin, 6)) return false;
        int radius = 3 + random.nextInt(3);
        Direction side = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        for (int i = -1; i <= 1; i++) if (!level.getBlockState(origin.relative(side, i).below()).isSolidRender()) return false;
        var gear = SomniumBlocks.STONE_GEAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getClockWise().getAxis());
        for (int along = -radius; along <= radius; along++) for (int up = -radius; up <= radius; up++) {
            double distance = Math.hypot(along, up);
            double outer = Math.cos(8 * Math.atan2(up, along)) > 0 ? radius + 0.5 : radius - 0.5;
            BlockPos pos = origin.relative(side, along).above(radius + up);
            if (distance > radius - 2 && distance <= outer && level.getBlockState(pos).isAir()) level.setBlock(pos, gear, Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
