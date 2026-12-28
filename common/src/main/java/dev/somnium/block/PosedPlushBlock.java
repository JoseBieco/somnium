package dev.somnium.block;

import dev.somnium.entity.GazeRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Pelúcia com duas poses: a Coruja abre um olho ao toque, e a Sentinela cobre o rosto enquanto alguém a olha. */
public class PosedPlushBlock extends PlushBlock {
    public static final BooleanProperty POSED = BooleanProperty.create("posed");
    private static final int PEEK_TICKS = 40, GLANCE_TICKS = 5;
    private static final double SHY_RANGE = 12;

    private final boolean shy;

    /** @param shy se é a que não gosta de ser olhada */
    public PosedPlushBlock(boolean shy, String sound, Properties properties) {
        super(PLUSH, sound, properties);
        this.shy = shy;
        registerDefaultState(stateDefinition.any().setValue(POSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, POSED); }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) { if (shy && !before.is(this)) level.scheduleTick(pos, this, GLANCE_TICKS); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!shy && !level.isClientSide() && !state.getValue(POSED)) {
            level.setBlock(pos, state.setValue(POSED, true), UPDATE_CLIENTS);
            level.scheduleTick(pos, this, PEEK_TICKS);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean pose = shy && isWatched(level, pos);
        if (pose != state.getValue(POSED)) level.setBlock(pos, state.setValue(POSED, pose), UPDATE_CLIENTS);
        if (shy) level.scheduleTick(pos, this, GLANCE_TICKS);
    }

    private static boolean isWatched(ServerLevel level, BlockPos pos) {
        Vec3 face = Vec3.atCenterOf(pos);
        for (ServerPlayer player : level.players()) if (!player.isSpectator() && player.getEyePosition().closerThan(face, SHY_RANGE) && GazeRules.isSeen(player.getEyePosition(), player.getViewVector(1), face)) return true;
        return false;
    }
}
