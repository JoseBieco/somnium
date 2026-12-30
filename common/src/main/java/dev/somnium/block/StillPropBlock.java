package dev.somnium.block;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O que o tempo deixou parado na Catedral: pombos em pleno voo e as três xícaras de café, uma ainda com vapor. */
public class StillPropBlock extends HorizontalDirectionalBlock {
    public enum Prop implements StringRepresentable {
        PIGEON, COFFEE, STEAM;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Prop> PROP = EnumProperty.create("prop", Prop.class);
    private static final VoxelShape BIRD = Block.box(3, 4, 2, 13, 13, 14), CUP = Block.box(5, 0, 5, 11, 6, 11);

    public StillPropBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PROP, Prop.PIGEON));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, PROP); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(PROP) == Prop.PIGEON ? BIRD : CUP; }
}
