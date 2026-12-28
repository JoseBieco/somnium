package dev.somnium.falseawakening;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Um objeto do quarto falso, certo ou errado. Quem decide o que um toque faz é o {@link FalseHeartBlockEntity}. */
public class OddBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty WRONG = BooleanProperty.create("wrong");
    /** Para onde o retrato olha, quanto a coberta subiu ou, na janela, a hora do dia. */
    public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 3);
    /** O pedaço, na ordem de {@link Odd#spots}. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    private final Odd odd;

    public OddBlock(Odd odd, Properties properties) {
        super(properties);
        this.odd = odd;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WRONG, false).setValue(PHASE, 0).setValue(PART, 0));
    }

    public Odd odd() { return odd; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, WRONG, PHASE, PART); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (odd) {
            case CLOCK -> against(state, 2, 2, 14, 14, 2);
            case PORTRAIT -> against(state, 1, 0, 15, 16, 2);
            // Sem ninguém ali, não há o que tocar.
            case SHADOW -> state.getValue(WRONG) ? against(state, 1, 0, 15, state.getValue(PART) == 0 ? 16 : 14, 1) : Shapes.empty();
            case PLANT -> against(state, 4, state.getValue(WRONG) ? 0 : 6, 12, state.getValue(WRONG) ? 12 : 16, 9);
            case WINDOW -> Shapes.block();
            case CANDLE -> Block.box(5, 0, 5, 11, 14, 11);
            case PLUSH -> Block.box(3, 0, 3, 13, 15, 13);
            case COFFEE -> Block.box(4, 0, 4, 12, 14, 12);
            case BED -> Block.box(0, 0, 0, 16, 9, 16);
        };
    }

    /** Uma caixa de {@code depth} pontos encostada na parede de trás. */
    private static VoxelShape against(BlockState state, int x0, int y0, int x1, int y1, int depth) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(x0, y0, 0, x1, y1, depth);
            case EAST -> Block.box(0, y0, x0, depth, y1, x1);
            case WEST -> Block.box(16 - depth, y0, x0, 16, y1, x1);
            default -> Block.box(x0, y0, 16 - depth, x1, y1, 16);
        };
    }

    /** Sem colisão, o jogo deixaria um balde apagar o objeto. */
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer dreamer) FalseHeartBlockEntity.near(server, pos).filter(heart -> !heart.isHeld(dreamer)).ifPresent(heart -> heart.touch(dreamer, pos));
        return InteractionResult.SUCCESS;
    }
}
