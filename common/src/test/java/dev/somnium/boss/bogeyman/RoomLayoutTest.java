package dev.somnium.boss.bogeyman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class RoomLayoutTest {
    private static final BlockPos CENTER = new BlockPos(100, 64, -40);

    @Test
    void osQuatroGiros() {
        Set<BlockPos> boxes = new HashSet<>();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos box = RoomLayout.at(CENTER, facing, RoomLayout.MUSIC_BOX);
            assertEquals(CENTER, RoomLayout.center(box, facing));
            boxes.add(box);
            for (Vec3i lamp : RoomLayout.LAMPS) assertTrue(RoomLayout.isInside(CENTER, Vec3.atCenterOf(RoomLayout.at(CENTER, facing, lamp))));
        }
        assertEquals(4, boxes.size());
        assertEquals(CENTER.offset(3, 1, 5), RoomLayout.at(CENTER, Direction.SOUTH, new Vec3i(3, 1, 5))); // o modelo olha para o sul
    }

    @Test
    void nadaNoMesmoLugar() {
        Set<Vec3i> taken = new HashSet<>(RoomLayout.bedCells());
        for (Vec3i wardrobe : RoomLayout.WARDROBES) for (Vec3i cell : RoomLayout.wardrobeCells(wardrobe)) assertTrue(taken.add(cell), "armário em " + cell);
        for (Vec3i cell : RoomLayout.chestCells()) assertTrue(taken.add(cell), "baú em " + cell);
        for (Vec3i lamp : RoomLayout.LAMPS) assertTrue(taken.add(lamp), "abajur em " + lamp);
        assertTrue(taken.add(RoomLayout.MUSIC_BOX));
        for (Vec3i door : RoomLayout.doorCells()) assertFalse(taken.contains(door.north()), "porta tapada em " + door);
    }

    @Test
    void oLimite() {
        assertTrue(RoomLayout.isInside(CENTER, Vec3.atBottomCenterOf(CENTER).add(13, 1, -13)));
        assertFalse(RoomLayout.isInside(CENTER, Vec3.atBottomCenterOf(CENTER).add(14, 1, 0)));
        assertFalse(RoomLayout.isInside(CENTER, Vec3.atBottomCenterOf(CENTER)));
        assertFalse(RoomLayout.isInside(CENTER, Vec3.atBottomCenterOf(CENTER).add(0, 15, 0)));
    }

    /** Pela distância em blocos, sem a sombra dos móveis; o teste em jogo mede a luz de verdade. */
    @Test
    void osAbajuresAlcancam() {
        List<Vec3i> lamps = RoomLayout.LAMPS;
        int lit = 0, all = 0;
        for (int x = -RoomLayout.HALF; x <= RoomLayout.HALF; x++) for (int z = -RoomLayout.HALF; z <= RoomLayout.HALF; z++, all++) {
            Vec3i feet = new Vec3i(x, 1, z);
            if (lamps.stream().anyMatch(lamp -> 15 - lamp.distManhattan(feet) >= BogeymanRules.LIT)) lit++;
        }
        assertTrue(lit >= all * 0.7, lit + " de " + all);
    }
}
