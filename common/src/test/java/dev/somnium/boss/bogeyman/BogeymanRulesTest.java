package dev.somnium.boss.bogeyman;

import static dev.somnium.boss.bogeyman.BogeymanRules.Attack.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import org.junit.jupiter.api.Test;

class BogeymanRulesTest {
    @Test
    void vida() {
        assertEquals(400, BogeymanRules.maxHealth(0));
        assertEquals(400, BogeymanRules.maxHealth(1));
        assertEquals(600, BogeymanRules.maxHealth(2));
        assertEquals(1024, BogeymanRules.maxHealth(40));
    }

    @Test
    void soSeFereNaLuz() {
        assertEquals(1, BogeymanRules.damageFactor(8, false, false, false));
        assertEquals(0.2F, BogeymanRules.damageFactor(7, false, false, false));
        assertEquals(0, BogeymanRules.damageFactor(15, true, false, false));
        assertEquals(1, BogeymanRules.damageFactor(0, false, true, false));
        assertEquals(0, BogeymanRules.damageFactor(7, false, false, true));
        assertEquals(1, BogeymanRules.damageFactor(8, false, false, true));
        assertEquals(1, BogeymanRules.damageFactor(0, false, true, true));
    }

    @Test
    void ritmo() {
        assertEquals(70, BogeymanRules.interval(180, 180, false));
        assertEquals(70, BogeymanRules.interval(90, 180, false));
        assertEquals(50, BogeymanRules.interval(89, 180, false));
        assertEquals(40, BogeymanRules.interval(180, 180, true));
        assertEquals(40, BogeymanRules.interval(1, 180, true));
    }

    @Test
    void avisosEDanos() {
        int[] warnings = {30, 20, 30, 30, 30, 40, 24, 20, 70};
        float[] damages = {8, 6, 5, 0, 6, 7, 4, 9, 12};
        for (Attack attack : Attack.values()) {
            assertEquals(warnings[attack.ordinal()], BogeymanRules.warning(attack));
            assertEquals(damages[attack.ordinal()], BogeymanRules.damage(attack));
        }
    }

    @Test
    void quandoSeEsconde() {
        assertFalse(BogeymanRules.mustHide(159, 26, 180));
        assertTrue(BogeymanRules.mustHide(160, 0, 180));
        assertTrue(BogeymanRules.mustHide(0, 27, 180));
    }

    @Test
    void nenhumSeRepeteETodosSaem() {
        var sequence = new BogeymanRules.Sequence();
        Set<Attack> seen = new HashSet<>();
        Attack last = null;
        for (int i = 0; i < 20; i++) {
            Attack next = sequence.next(3, true, 2, false);
            assertNotEquals(last, next);
            seen.add(last = next);
        }
        assertEquals(Set.of(SWEEP, HANGERS, HANDS, CEILING, BREATH), seen);
    }

    @Test
    void soOQueServe() {
        var sequence = new BogeymanRules.Sequence();
        for (int i = 0; i < 20; i++) {
            assertNotEquals(HANDS, sequence.next(3, false, 2, false));
            assertNotEquals(BREATH, sequence.next(3, true, 0, false));
            assertNotEquals(SWEEP, sequence.next(5.1, true, 2, false));
            assertNotEquals(HANGERS, sequence.next(14.1, true, 2, false));
        }
        sequence.used(CEILING);
        assertNull(sequence.next(Double.MAX_VALUE, false, 0, false));
    }

    @Test
    void quartoAcesoChamaOSopro() {
        var sequence = new BogeymanRules.Sequence();
        assertEquals(BREATH, sequence.next(3, true, 6, true));
        assertNotEquals(BREATH, sequence.next(3, true, 6, true));
        assertEquals(BREATH, sequence.next(3, true, 6, true));
    }

    @Test
    void coragem() {
        assertEquals(13, BogeymanRules.dealt(10, true), 0.001);
        assertEquals(10, BogeymanRules.dealt(10, false));
        assertEquals(8, BogeymanRules.taken(10, true), 0.001);
        assertEquals(10, BogeymanRules.taken(10, false));
    }

    @Test
    void esconderijosPorVida() {
        assertEquals(0, BogeymanRules.seeksDue(241, 400));
        assertEquals(1, BogeymanRules.seeksDue(240, 400));
        assertEquals(1, BogeymanRules.seeksDue(121, 400));
        assertEquals(2, BogeymanRules.seeksDue(120, 400));
    }
}
