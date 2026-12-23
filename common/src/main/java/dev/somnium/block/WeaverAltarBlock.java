package dev.somnium.block;

import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** O altar do Mostrador Partido. O que ele decide está em {@link WeaverAltarBlockEntity}. */
public class WeaverAltarBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(3, 4, 3, 13, 11, 13), Block.box(1, 11, 1, 15, 15, 15));

    public WeaverAltarBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.is(SomniumItems.DREAM_HOURGLASS) ? touch(level, pos, player, stack) : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) { return touch(level, pos, player, ItemStack.EMPTY); }

    private static InteractionResult touch(Level level, BlockPos pos, Player player, ItemStack held) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer toucher && server.getBlockEntity(pos) instanceof WeaverAltarBlockEntity altar) altar.touch(server, toucher, held);
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WeaverAltarBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != SomniumBlocks.WEAVER_ALTAR_ENTITY ? null : (where, pos, blockState, altar) -> ((WeaverAltarBlockEntity) altar).tick((ServerLevel) where);
    }
}
