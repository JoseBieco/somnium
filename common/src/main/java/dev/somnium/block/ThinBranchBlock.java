package dev.somnium.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Galho fino: os dedos das árvores da Paralisia. Ao contrário da cerca, não se liga aos vizinhos. */
public class ThinBranchBlock extends RotatedPillarBlock {
    private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(
        Direction.Axis.X, Block.box(0, 5, 5, 16, 11, 11), Direction.Axis.Y, Block.box(5, 0, 5, 11, 16, 11), Direction.Axis.Z, Block.box(5, 5, 0, 11, 11, 16));

    public ThinBranchBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPES.get(state.getValue(AXIS)); }

    /** Sem isto, os mobs acham que dá para atravessar o galho e ficam empurrando. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) { return false; }
}
