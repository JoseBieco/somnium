package dev.somnium.boss.mirror;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import dev.somnium.boss.mirror.DoubleRules.Attack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class DoubleRulesTest {
    @Test
    void vidaPorJogador() {
        assertEquals(DoubleRules.maxHealth(1) * 1.5F, DoubleRules.maxHealth(2));
        assertEquals(1024, DoubleRules.maxHealth(9));
    }

    @Test
    void duasTrocas() {
        assertFalse(DoubleRules.isSwapDue(61, 100, 0));
        assertTrue(DoubleRules.isSwapDue(60, 100, 0));
        assertFalse(DoubleRules.isSwapDue(50, 100, 1));
        assertTrue(DoubleRules.isSwapDue(30, 100, 1));
        assertFalse(DoubleRules.isSwapDue(1, 100, 2));
    }

    @Test
    void rachaAosPoucos() {
        assertEquals(0, DoubleRules.cracks(100, 100));
        assertEquals(1, DoubleRules.cracks(70, 100));
        assertEquals(2, DoubleRules.cracks(40, 100));
        assertEquals(3, DoubleRules.cracks(10, 100));
    }

    /** Nenhum sai duas vezes seguidas, e a flecha só sai para quem atirou. */
    @Test
    void ordemDoDuelo() {
        var random = new Random(3);
        for (boolean arrows : new boolean[] {false, true}) {
            var sequence = new DoubleRules.Sequence();
            Map<Attack, Integer> count = new EnumMap<>(Attack.class);
            Attack last = null;
            for (int i = 0; i < 1000; i++) {
                Attack next = sequence.next(random::nextInt, attack -> attack != Attack.SHOT || arrows);
                assertNotEquals(last, next);
                count.merge(next, 1, Integer::sum);
                last = next;
            }
            assertEquals(arrows ? 4 : 3, count.size());
        }
    }

    /** Vale para as quatro direções da casa. */
    @Test
    void oEspelho() {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var layout = new MirrorLayout(new BlockPos(40, 70, -9), front);
            Vec3 pos = layout.at(5, 3).add(0, 1.5, 0), other = layout.mirror(pos);
            assertEquals(5, layout.along(other), 1e-6);
            assertEquals(-3, layout.across(other), 1e-6);
            assertEquals(pos.y, other.y, 1e-6);
            assertTrue(layout.isInside(pos) && layout.isInside(other));
            Vec3 look = Vec3.directionFromRotation(0, 25), seen = Vec3.directionFromRotation(0, layout.mirrorYaw(25));
            assertEquals(0, layout.mirrorWay(look).distanceTo(seen), 1e-5);
            assertEquals(-1, layout.side(layout.clamp(layout.at(0, 6), -1)));
            assertFalse(layout.isInside(layout.at(0, 15)));
        }
    }

    @Test
    void aDicaVemMaisCedoDepoisDaPrimeiraQuebra() {
        assertEquals(400, DoubleRules.hint(0));
        assertEquals(200, DoubleRules.hint(1));
        assertEquals(200, DoubleRules.hint(5));
    }
}
