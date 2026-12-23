package dev.somnium.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Pedra da arena. {@code part} só muda o desenho: lisa, aro, marca de hora, ponteiro e engrenagem. */
public class DialStoneBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);
    public static final int PLAIN = 0, RING = 1, HOUR = 2, HAND = 3, GEAR = 4;

    public DialStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, PLAIN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
}
