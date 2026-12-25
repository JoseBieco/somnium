package dev.somnium.falseawakening;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jspecify.annotations.Nullable;

/** Fica enterrado sob o arco da Clareira falsa. {@code FACING} aponta para o lado de onde se chega. O que ele decide está em {@link FalseHeartBlockEntity}. */
public class FalseHeartBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public FalseHeartBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FalseHeartBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != SomniumBlocks.FALSE_HEART_ENTITY ? null : (where, pos, blockState, heart) -> ((FalseHeartBlockEntity) heart).tick((ServerLevel) where);
    }
}
