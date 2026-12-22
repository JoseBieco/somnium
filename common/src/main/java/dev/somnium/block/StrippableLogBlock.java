package dev.somnium.block;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Tronco que o machado descasca. O jogo faz isso por um arquivo único do machado, que só um mod pode sobrescrever. */
public class StrippableLogBlock extends RotatedPillarBlock {
    private final Supplier<Block> stripped;

    public StrippableLogBlock(Supplier<Block> stripped, Properties properties) {
        super(properties);
        this.stripped = stripped;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ItemTags.AXES)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        BlockState result = stripped.get().withPropertiesOf(state);
        level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS);
        level.setBlock(pos, result, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, result));
        stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        return InteractionResult.SUCCESS;
    }
}
