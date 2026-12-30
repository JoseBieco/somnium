package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Pelúcia do Duplo tem a aparência de quem a ganhou. */
public class DoublePlushBlock extends PlushBlock implements EntityBlock {
    public DoublePlushBlock(Properties properties) { super(PLUSH, "double", properties); }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DoublePlushBlockEntity(pos, state); }
}
