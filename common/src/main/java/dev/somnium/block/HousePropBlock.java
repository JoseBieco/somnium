package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O que há nos cômodos da Casa do Lago. Na casa de baixo, {@code HALF} de cima: tudo pende do teto. */
public class HousePropBlock extends HorizontalDirectionalBlock {
    public enum Prop implements StringRepresentable {
        CHAIR("chair", 0.625, 0, false), FALLEN_CHAIR("fallen_chair", 0.8, 0, false), SET_PLACE("set_place", 0.2, 0.5, false), USED_PLACE("used_place", 0.2, 0.5, false), MADE_BED("made_bed", 0.56, 0, true), SLEPT_BED("slept_bed", 0.6, 0, true);

        private final String name;
        private final double height;
        /** Quanto fica abaixo do próprio bloco: a mesa tem meio bloco de altura. */
        private final double sunk;
        /** Ocupa também o bloco da frente. */
        private final boolean isLong;

        Prop(String name, double height, double sunk, boolean isLong) {
            this.name = name;
            this.height = height;
            this.sunk = sunk;
            this.isLong = isLong;
        }

        @Override
        public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Prop> PROP = EnumProperty.create("prop", Prop.class);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    public HousePropBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PROP, Prop.CHAIR).setValue(HALF, Half.BOTTOM));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, PROP, HALF); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Prop prop = state.getValue(PROP);
        var box = new AABB(0.0625, -prop.sunk, 0.0625, 0.9375, prop.height - prop.sunk, 0.9375);
        if (state.getValue(HALF) == Half.TOP) box = new AABB(box.minX, 1 - box.maxY, box.minZ, box.maxX, 1 - box.minY, box.maxZ);
        return Shapes.create(prop.isLong ? box.expandTowards(state.getValue(FACING).getUnitVec3()) : box);
    }

    /** Pratos não atrapalham quem passa. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(PROP).sunk > 0 ? Shapes.empty() : getShape(state, level, pos, context); }
}
