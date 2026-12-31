package dev.somnium.boss.mirror;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class MirrorLayoutTest {
    /** A sala nasce em qualquer um dos quatro giros. */
    @Test
    void oEspelhoValeNosQuatroGiros() {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var layout = new MirrorLayout(new BlockPos(10, 64, -20), front);
            Vec3 here = layout.at(3, 5), there = layout.mirror(here);
            assertEquals(3, layout.along(there), 1e-6);
            assertEquals(-5, layout.across(there), 1e-6);
            assertEquals(0, layout.mirror(there).distanceTo(here), 1e-6);
            for (int yaw = -180; yaw < 180; yaw += 30) assertEquals(0, layout.mirrorWay(Vec3.directionFromRotation(0, yaw)).distanceTo(Vec3.directionFromRotation(0, layout.mirrorYaw(yaw))), 1e-3);
        }
    }
}
