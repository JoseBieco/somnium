package dev.somnium.block;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Película do Arco do Despertar. Quem conta o tempo do jogador é {@link dev.somnium.travel.DreamTransitions}. */
public class AwakeningPortalBlock extends Block {
    /** O lado em que a película se estende. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape SHAPE = Block.box(0, 0, 6, 16, 16, 10), TURNED = Block.box(6, 0, 0, 10, 16, 16);

    public AwakeningPortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AXIS); }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(AXIS) == Direction.Axis.X ? SHAPE : TURNED; }

    /** Faíscas que se soltam da película e um tilintar de vez em quando. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean turned = state.getValue(AXIS) == Direction.Axis.Z;
        double along = random.nextDouble(), x = pos.getX() + (turned ? 0.5 : along), y = pos.getY() + random.nextDouble(), z = pos.getZ() + (turned ? along : 0.5);
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.END_ROD, x, y, z, (random.nextDouble() - 0.5) * 0.02, 0.01, (random.nextDouble() - 0.5) * 0.06);
        if (random.nextInt(120) == 0) level.playLocalSound(pos, SomniumSounds.of("block.awakening_portal.ambient"), SoundSource.BLOCKS, 0.5F, 0.9F + random.nextFloat() * 0.2F, false);
    }

    /** Sem colisão, o jogo deixaria um balde apagar o portal. */
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }
}
