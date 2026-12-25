package dev.somnium.block;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/** Mostrador: nove deles num quadrado, virados para o mesmo lado, viram um relógio só. */
public class ClockFaceBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** 0 é um relógio sozinho; de 1 a 9, o pedaço do grande, por linha, a partir do alto à esquerda de quem olha. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 9);
    public static final int ALONE = 0, MIDDLE = 5;

    public ClockFaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, ALONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, PART); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    /** O lugar do pedaço {@code part}, sendo {@code first} o do pedaço 1. */
    private static BlockPos cell(BlockPos first, Direction facing, int part) { return first.relative(facing.getCounterClockWise(), (part - 1) % 3).below((part - 1) / 3); }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) {
        if (level.isClientSide() || before.is(this) || state.getValue(PART) != ALONE) return;
        Direction facing = state.getValue(FACING);
        for (int mine = 1; mine <= 9; mine++) {
            BlockPos first = pos.relative(facing.getClockWise(), (mine - 1) % 3).above((mine - 1) / 3);
            boolean whole = true;
            for (int part = 1; part <= 9 && whole; part++) whole = level.getBlockState(cell(first, facing, part)) == state;
            if (!whole) continue;
            for (int part = 1; part <= 9; part++) level.setBlock(cell(first, facing, part), state.setValue(PART, part), UPDATE_CLIENTS);
            return;
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        int mine = state.getValue(PART);
        if (mine == ALONE) return;
        Direction facing = state.getValue(FACING);
        BlockPos first = pos.relative(facing.getClockWise(), (mine - 1) % 3).above((mine - 1) / 3);
        for (int part = 1; part <= 9; part++) {
            BlockPos other = cell(first, facing, part);
            if (level.getBlockState(other) == state.setValue(PART, part)) level.setBlock(other, state.setValue(PART, ALONE), UPDATE_CLIENTS);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ClockBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) { return ticker(level, type); }

    static <T extends BlockEntity> @Nullable BlockEntityTicker<T> ticker(Level level, BlockEntityType<T> type) {
        return level.isClientSide() && type == SomniumBlocks.CLOCK_ENTITY ? (where, pos, state, clock) -> ((ClockBlockEntity) clock).tick(where) : null;
    }
}
