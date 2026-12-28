package dev.somnium.block;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Abajur de 3 blocos do Quarto Gigante. A luz sai do pé: da cúpula, ela mal chegaria ao chão. */
public class GiantLampBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    /** {@code GOLDEN}: os seis estão acesos e dão Coragem. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT, GOLDEN = BooleanProperty.create("golden");
    private static final VoxelShape[] SHAPES = {Shapes.or(Block.box(2, 0, 2, 14, 3, 14), Block.box(6, 3, 6, 10, 16, 10)), Block.box(6, 0, 6, 10, 16, 10), Block.box(1, 0, 1, 15, 14, 15)};

    public GiantLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(LIT, true).setValue(GOLDEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART, LIT, GOLDEN); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPES[state.getValue(PART)]; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            set(server, pos.below(state.getValue(PART)), !state.getValue(LIT));
            sound(server, pos, !state.getValue(LIT));
        }
        return InteractionResult.SUCCESS;
    }

    public static void sound(ServerLevel level, BlockPos pos, boolean lit) { level.playSound(null, pos, SomniumSounds.of(lit ? "block.giant_lamp.light" : "block.giant_lamp.snuff"), SoundSource.BLOCKS, 1, 1); }

    /** Apaga só o desenho da cúpula, ou a deixa de novo como a base. */
    public static void flicker(ServerLevel level, BlockPos base, boolean restore) {
        BlockState foot = level.getBlockState(base), shade = level.getBlockState(base.above(2));
        if (foot.getBlock() instanceof GiantLampBlock && shade.getBlock() instanceof GiantLampBlock) level.setBlock(base.above(2), shade.setValue(LIT, restore && foot.getValue(LIT)), UPDATE_CLIENTS);
    }

    public static void gild(ServerLevel level, BlockPos base, boolean golden) {
        BlockState shade = level.getBlockState(base.above(2));
        if (shade.getBlock() instanceof GiantLampBlock) level.setBlock(base.above(2), shade.setValue(GOLDEN, golden), UPDATE_CLIENTS);
    }

    public static void set(ServerLevel level, BlockPos base, boolean lit) {
        for (int part = 0; part < 3; part++) {
            BlockState state = level.getBlockState(base.above(part));
            if (state.getBlock() instanceof GiantLampBlock) level.setBlock(base.above(part), state.setValue(LIT, lit), UPDATE_CLIENTS);
        }
    }
}
