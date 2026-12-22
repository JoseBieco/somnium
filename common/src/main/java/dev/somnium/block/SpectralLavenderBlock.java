package dev.somnium.block;

import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SpectralLavenderBlock extends VegetationBlock {
    /** Tag própria: pôr a Pedra de Insônia na do jogo deixaria qualquer flor crescer no Pesadelo. */
    static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, Somnium.id("supports_spectral_lavender"));
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

    public SpectralLavenderBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) { return state.is(SOIL); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}
