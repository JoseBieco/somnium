package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Escorregador de areia molhada: leva quem pisa para o lado de baixo, mais depressa do que se anda. Por isso só se desce. */
public class SandSlideBlock extends HorizontalDirectionalBlock {
    private static final double SPEED = 0.5;
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(0, 4, 4, 16, 8, 16), Block.box(0, 8, 8, 16, 12, 16), Block.box(0, 12, 12, 16, 16, 16)));

    /** O lado para onde se escorrega é o {@code FACING}. */
    public SandSlideBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPES.get(state.getValue(FACING)); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        Vec3 down = state.getValue(FACING).getUnitVec3(), move = entity.getDeltaMovement();
        entity.setDeltaMovement(move.add(down.scale(Math.max(0, SPEED - move.dot(down)))));
        entity.resetFallDistance();
    }
}
