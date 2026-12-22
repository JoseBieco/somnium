package dev.somnium.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Tábua que não faz sombra: a luz passa sem perder força além da distância. */
public class DreamPlanksBlock extends Block {
    public DreamPlanksBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
