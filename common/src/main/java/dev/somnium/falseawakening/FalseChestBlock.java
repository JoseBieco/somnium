package dev.somnium.falseawakening;

import dev.somnium.block.DawnChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** O baú do corredor: dá o prêmio uma vez a cada um, e só depois do terceiro quarto. */
public class FalseChestBlock extends DawnChestBlock {
    public FalseChestBlock(Properties properties) { super(properties); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer dreamer && !FalseHeartBlockEntity.near(server, pos).map(heart -> heart.claim(dreamer)).orElse(false))
            dreamer.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.false_awakening.empty"));
        return InteractionResult.SUCCESS;
    }
}
