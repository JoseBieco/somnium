package dev.somnium.falseawakening;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer dreamer && !state.getValue(OPEN)) {
            dreamer.sendOverlayMessage(Component.translatable("somnium.false_awakening.locked"));
            level.playSound(null, pos, SomniumSounds.of("block.false_awakening.locked"), SoundSource.BLOCKS, 0.8F, 1);
        }
        return InteractionResult.SUCCESS;
    }
}
