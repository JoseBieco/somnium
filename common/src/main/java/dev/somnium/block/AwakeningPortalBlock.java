package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Película do Arco do Despertar. Quem conta o tempo do jogador é {@link dev.somnium.travel.DreamTransitions}. */
public class AwakeningPortalBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 6, 16, 16, 10);

    public AwakeningPortalBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    /** Sem colisão, o jogo deixaria um balde apagar o portal. */
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }
}
