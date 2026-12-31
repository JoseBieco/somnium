package dev.somnium.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Um pedaço de torre do ataque Castelinhos. Desfaz-se sozinho, também se o servidor cair no meio da luta. */
public class SandSpireBlock extends Block {
    public SandSpireBlock(Properties properties) { super(properties); }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { level.destroyBlock(pos, false); }
}
