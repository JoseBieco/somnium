package dev.somnium.block;

import org.jspecify.annotations.Nullable;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mostra quem está na frente dele, com um instante de atraso. */
public class StandingMirrorBlock extends TallFurnitureBlock implements EntityBlock {
    private static final VoxelShape ALONG_X = Block.box(0, 0, 5, 16, 16, 11), ALONG_Z = Block.box(5, 0, 0, 11, 16, 16);

    public StandingMirrorBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z; }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new StandingMirrorBlockEntity(pos, state) : null; }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() || type != SomniumBlocks.STANDING_MIRROR_ENTITY ? null : (where, pos, blockState, mirror) -> ((StandingMirrorBlockEntity) mirror).watch(where);
    }
}
