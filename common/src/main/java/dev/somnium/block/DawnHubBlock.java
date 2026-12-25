package dev.somnium.block;

import dev.somnium.boss.waker.DawnHubBlockEntity;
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

/** O miolo do mostrador do mirante. {@code FACING} aponta para o lado da porta da Torre. O que ele decide está em {@link DawnHubBlockEntity}. */
public class DawnHubBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public DawnHubBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DawnHubBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != SomniumBlocks.DAWN_HUB_ENTITY ? null : (where, pos, blockState, hub) -> ((DawnHubBlockEntity) hub).tick((ServerLevel) where);
    }
}
