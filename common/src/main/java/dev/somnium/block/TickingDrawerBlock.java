package dev.somnium.block;

import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Gaveteiro de relojoeiro: guarda como um baú, e de vez em quando algo tiquetaqueia lá dentro. */
public class TickingDrawerBlock extends BedsideTableBlock {
    private static final int SELDOM = 60;

    public TickingDrawerBlock(Properties properties) { super(properties); }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(SELDOM) == 0) level.playLocalSound(pos, SomniumSounds.of("block.false_awakening.tick"), SoundSource.BLOCKS, 0.4F, 1.3F, false);
    }
}
