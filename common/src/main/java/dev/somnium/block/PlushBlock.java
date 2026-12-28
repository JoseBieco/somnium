package dev.somnium.block;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundSource;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Enfeite de pano que olha para quem o põe e faz um som ao toque. */
public class PlushBlock extends HorizontalDirectionalBlock {
    public static final VoxelShape PLUSH = Block.box(3, 0, 3, 13, 15, 13), HOOD = Block.box(0, 0, 0, 16, 16, 16);

    private final VoxelShape shape;
    private final String sound;

    /** @param sound o que se ouve ao tocar, em {@code block.plush} */
    public PlushBlock(VoxelShape shape, String sound, Properties properties) {
        super(properties);
        this.sound = "block.plush." + sound;
        this.shape = shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return shape; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) level.playSound(null, pos, SomniumSounds.of(sound), SoundSource.BLOCKS, 0.8F, 0.95F + level.getRandom().nextFloat() * 0.1F);
        return InteractionResult.SUCCESS;
    }
}
