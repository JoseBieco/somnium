package dev.somnium.block;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** O Guarda-sol do Pestana: o cabo ocupa dois blocos, e o pano cobre 3 por 3 por cima. Um toque troca o sonho pintado por dentro. */
public class ParasolBlock extends Block {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty DREAM = IntegerProperty.create("dream", 0, 4);
    /** O pano preto só existe na Galeria do Castelo. */
    public static final int BLACK = 4;
    private static final VoxelShape POLE = Block.box(6, 0, 6, 10, 16, 10);

    public ParasolBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(DREAM, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(HALF, DREAM); }

    private static boolean isLower(BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return POLE; }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (!context.getLevel().isInsideBuildHeight(above.getY()) || !context.getLevel().getBlockState(above).canBeReplaced(context)) return null;
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) { level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER)); }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (side != (isLower(state) ? Direction.UP : Direction.DOWN)) return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
        return neighbor.is(this) && neighbor.getValue(HALF) != state.getValue(HALF) ? state.setValue(DREAM, neighbor.getValue(DREAM)) : Blocks.AIR.defaultBlockState();
    }

    /** No Criativo, quebrar a metade de cima não pode soltar o item da de baixo. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos foot = pos.below();
        if (!level.isClientSide() && player.preventsBlockDrops() && !isLower(state) && level.getBlockState(foot).is(this)) level.setBlock(foot, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.is(SomniumBlocks.GALLERY_PARASOL)) return InteractionResult.PASS; // os do teto do Castelo são de lá
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.setValue(DREAM, (state.getValue(DREAM) + 1) % BLACK)); // a outra metade acompanha em updateShape
            level.playSound(null, pos, SomniumSounds.of("entity.sandman.open"), SoundSource.BLOCKS, 0.5F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }
}
