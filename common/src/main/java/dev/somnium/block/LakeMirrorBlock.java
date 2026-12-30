package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O fundo do lago da Casa do Lago: segura a água e, sob o convés, deixa passar quem mergulha. */
public class LakeMirrorBlock extends HalfTransparentBlock {
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");

    public LakeMirrorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SOLID, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SOLID); }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(SOLID) ? Shapes.block() : Shapes.empty(); }
}
