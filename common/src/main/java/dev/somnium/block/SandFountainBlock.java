package dev.somnium.block;

import java.util.Locale;

import dev.somnium.boss.sandman.CourtLayout;
import dev.somnium.boss.sandman.SandHubBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bacia de uma das quatro fontes do pátio. */
public class SandFountainBlock extends Block {
    public enum Water implements StringRepresentable {
        FULL, DRY, BURIED;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Water> WATER = EnumProperty.create("water", Water.class);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public SandFountainBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATER, Water.FULL));
    }

    public static void set(ServerLevel level, BlockPos pos, Water water) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SandFountainBlock && state.getValue(WATER) != water) level.setBlockAndUpdate(pos, state.setValue(WATER, water));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(WATER); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who)
            for (BlockPos hub : CourtLayout.hubs(pos)) if (server.getBlockEntity(hub) instanceof SandHubBlockEntity owner) owner.useFountain(server, pos, who, stack);
        return InteractionResult.SUCCESS;
    }

    /** Seca, ela torna a encher. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { if (state.getValue(WATER) == Water.DRY) set(level, pos, Water.FULL); }
}
