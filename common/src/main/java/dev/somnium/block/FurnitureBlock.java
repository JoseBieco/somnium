package dev.somnium.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Móvel gigante de um bloco só, com modelo maior que ele. A estrutura põe barreiras onde o modelo passa para os vizinhos. */
public class FurnitureBlock extends HorizontalDirectionalBlock {
    public FurnitureBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
}
