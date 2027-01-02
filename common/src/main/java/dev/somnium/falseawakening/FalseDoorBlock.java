package dev.somnium.falseawakening;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

/** Parece uma porta de carvalho, mas só o quarto a abre. */
public class FalseDoorBlock extends DoorBlock {
    public FalseDoorBlock(Properties properties) { super(BlockSetType.IRON, properties); }

    /** Nem redstone nem a falta do chão a abrem. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {}

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbor, BlockState beside, RandomSource random) { return state; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer dreamer && !state.getValue(OPEN)) {
            dreamer.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.false_awakening.locked"));
            level.playSound(null, pos, SomniumSounds.of("block.false_awakening.locked"), SoundSource.BLOCKS, 0.8F, 1);
        }
        return InteractionResult.SUCCESS;
    }
}
