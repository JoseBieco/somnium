package dev.somnium.boss.bogeyman;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;

/** Onde fica cada coisa do Quarto Gigante, a partir do bloco do meio do piso. O modelo olha para o sul, onde está a porta. */
public final class RoomLayout {
    /** Do centro à parede, sem contá-la, e a altura livre. */
    public static final int HALF = 13, HEIGHT = 14;
    public static final int WARDROBE_HALF = 2, WARDROBE_DEPTH = 2, WARDROBE_HEIGHT = 7;
    public static final Vec3i MUSIC_BOX = new Vec3i(0, 1, 7);
    /** Longe das paredes: cada abajur alcança 7 blocos com luz 8, e o que cai na parede se perde. */
    public static final List<Vec3i> LAMPS = List.of(new Vec3i(-7, 1, -8), new Vec3i(7, 1, -8), new Vec3i(-7, 1, 0), new Vec3i(7, 1, 0), new Vec3i(-7, 1, 8), new Vec3i(7, 1, 8));
    /** O bloco do meio de cada armário, encostado na parede. */
    public static final List<Vec3i> WARDROBES = List.of(new Vec3i(HALF, 1, 0), new Vec3i(0, 1, HALF), new Vec3i(-HALF, 1, 0));
    private static final int BED_HALF = 2, BED_HEAD = -11, BED_FOOT = -5, DOOR_X = 7, DOOR_WIDTH = 3, DOOR_HEIGHT = 5;

    private RoomLayout() {}

    /** Só vale para deslocamentos com {@code facing} horizontal. */
    public static Vec3i turn(Direction facing, Vec3i offset) {
        int x = offset.getX(), y = offset.getY(), z = offset.getZ();
        return switch (facing) {
            case WEST -> new Vec3i(-z, y, x);
            case NORTH -> new Vec3i(-x, y, -z);
            case EAST -> new Vec3i(z, y, -x);
            default -> offset;
        };
    }

    public static BlockPos at(BlockPos center, Direction facing, Vec3i offset) { return center.offset(turn(facing, offset)); }

    public static BlockPos center(BlockPos box, Direction facing) { return box.subtract(turn(facing, MUSIC_BOX)); }

    public static boolean isInside(BlockPos center, Vec3 pos) {
        Vec3 middle = Vec3.atBottomCenterOf(center);
        double up = pos.y - middle.y;
        return Math.abs(pos.x - middle.x) <= HALF + 0.5 && Math.abs(pos.z - middle.z) <= HALF + 0.5 && up >= 1 && up < 1 + HEIGHT;
    }

    /** Para onde o armário se abre. */
    public static Direction wardrobeFront(Vec3i wardrobe) {
        return wardrobe.getZ() < 0 ? Direction.SOUTH : wardrobe.getZ() > 0 ? Direction.NORTH : wardrobe.getX() < 0 ? Direction.EAST : Direction.WEST;
    }

    public static List<Vec3i> wardrobeCells(Vec3i wardrobe) {
        Direction front = wardrobeFront(wardrobe), side = front.getClockWise();
        List<Vec3i> cells = new ArrayList<>();
        for (int across = -WARDROBE_HALF; across <= WARDROBE_HALF; across++) for (int out = 0; out < WARDROBE_DEPTH; out++) for (int up = 0; up < WARDROBE_HEIGHT; up++)
            cells.add(wardrobe.relative(side, across).relative(front, out).above(up));
        return cells;
    }

    /** O baú de brinquedos, com a tampa. */
    public static List<Vec3i> chestCells() {
        List<Vec3i> cells = new ArrayList<>();
        for (int x = 8; x <= 12; x++) for (int z = -12; z <= -10; z++) for (int y = 1; y <= 3; y++) cells.add(new Vec3i(x, y, z));
        return cells;
    }

    /** O chão sob a cama e o colchão, com 2 de altura. */
    public static List<Vec3i> bedCells() {
        List<Vec3i> cells = new ArrayList<>();
        for (int x = -BED_HALF; x <= BED_HALF; x++) for (int z = BED_HEAD; z <= BED_FOOT; z++) for (int y = 1; y <= 2; y++) cells.add(new Vec3i(x, y, z));
        return cells;
    }

    /** O vão da porta, na espessura da parede sul. */
    public static List<Vec3i> doorCells() {
        List<Vec3i> cells = new ArrayList<>();
        for (int x = 0; x < DOOR_WIDTH; x++) for (int y = 1; y <= DOOR_HEIGHT; y++) cells.add(new Vec3i(DOOR_X + x, y, HALF + 1));
        return cells;
    }
}
