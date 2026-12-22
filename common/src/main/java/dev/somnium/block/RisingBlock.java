package dev.somnium.block;

import dev.somnium.entity.RisingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Areia que cai para cima. */
public class RisingBlock extends FallingBlock {
    public RisingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isFree(level.getBlockState(pos.above()))) RisingBlockEntity.rise(level, pos, state);
    }

    /** O pó da areia comum cai por baixo; aqui não há o que cair. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}

    @Override
    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) { return state.getMapColor(level, pos).col; }
}
