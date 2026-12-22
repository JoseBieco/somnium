package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SpectralCobwebBlock extends WebBlock {
    public SpectralCobwebBlock(Properties properties) {
        super(properties);
    }

    /** As regras de espada e tesoura do jogo citam só a teia comum, então o ritmo dela é copiado aqui. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        ItemStack tool = player.getMainHandItem();
        return tool.is(ItemTags.SWORDS) || tool.is(Items.SHEARS) ? Blocks.COBWEB.defaultBlockState().getDestroyProgress(player, level, pos)
            : super.getDestroyProgress(state, player, level, pos);
    }
}
