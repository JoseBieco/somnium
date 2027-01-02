package dev.somnium.block;

import dev.somnium.boss.watchmaker.RoseLayout;
import dev.somnium.boss.watchmaker.WatchHubBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A gaveta da encomenda, na mureta atrás da bancada e virada para o relógio. Fica aberta enquanto houver algo para alguém. */
public class WatchDrawerBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public WatchDrawerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, OPEN); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer owner) {
            BlockPos hub = pos.relative(state.getValue(FACING), RoseLayout.DRAWER);
            if (!(server.getBlockEntity(hub) instanceof WatchHubBlockEntity watch && watch.claim(owner))) owner.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.watchmaker.nothing"));
        }
        return InteractionResult.SUCCESS;
    }
}
