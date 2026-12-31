package dev.somnium.block;

import org.jspecify.annotations.Nullable;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Guarda-roupa de 2 blocos de altura. O que ele guarda fica na metade de baixo. */
public class WardrobeBlock extends TallFurnitureBlock implements EntityBlock, WorldlyContainerHolder {
    public static final int WIDE = 3;
    /** Quanto as portas estão abertas. */
    public static final IntegerProperty OPEN = IntegerProperty.create("open", 0, WIDE);

    public WardrobeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    static void set(Level level, BlockPos foot, int open) {
        for (BlockPos pos : new BlockPos[] {foot, foot.above()}) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof WardrobeBlock) level.setBlock(pos, state.setValue(OPEN, open), UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(foot(state, pos)) instanceof FurnitureBlockEntity furniture) player.openMenu(furniture);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { if (level.getBlockEntity(pos) instanceof FurnitureBlockEntity furniture) furniture.recheck(); }

    /** Um funil em cima só vê a metade de cima, que não guarda nada. */
    @Override
    public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) { return level.getBlockEntity(foot(state, pos)) instanceof FurnitureBlockEntity furniture ? furniture : null; }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) { return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(foot(state, pos))); }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new FurnitureBlockEntity(pos, state) : null; }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != SomniumBlocks.FURNITURE_ENTITY ? null : (where, pos, blockState, furniture) -> ((FurnitureBlockEntity) furniture).tick((ServerLevel) where);
    }
}
