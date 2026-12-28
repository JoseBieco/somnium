package dev.somnium.falseawakening;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Os nove objetos que podem estar errados. As posições contam do piso, no meio do quarto; o norte é o lado da porta de saída. */
public enum Odd {
    CLOCK("clock", Direction.SOUTH, new BlockPos(2, 3, -4)),
    PORTRAIT("portrait", Direction.SOUTH, new BlockPos(-2, 2, -4)),
    SHADOW("shadow", Direction.NORTH, new BlockPos(-2, 1, 4), new BlockPos(-2, 2, 4)),
    PLANT("plant", Direction.WEST, new BlockPos(4, 2, -2)),
    WINDOW("window", Direction.EAST, new BlockPos(-5, 3, 0), new BlockPos(-5, 3, -1), new BlockPos(-5, 2, 0), new BlockPos(-5, 2, -1)),
    CANDLE("candle", Direction.EAST, new BlockPos(-4, 2, -4)),
    PLUSH("plush", Direction.WEST, new BlockPos(4, 2, 1)),
    COFFEE("coffee", Direction.EAST, new BlockPos(-4, 2, -3)),
    BED("bed", Direction.SOUTH, new BlockPos(4, 1, 3), new BlockPos(4, 1, 4));

    public final String id;
    public final Direction facing;
    public final List<BlockPos> spots;

    Odd(String id, Direction facing, BlockPos... spots) {
        this.id = id;
        this.facing = facing;
        this.spots = List.of(spots);
    }
}
