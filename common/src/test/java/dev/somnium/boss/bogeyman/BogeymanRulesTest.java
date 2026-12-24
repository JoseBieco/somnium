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
        int[] warnings = {30, 20, 30, 30};
        float[] damages = {8, 6, 5, 0};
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
    void ordemDosAtaques() {
        var sequence = new BogeymanRules.Sequence();
        for (int i = 0; i < 20; i++) assertEquals(LUNGE, sequence.next(true, 20, true, 6));
        Set<Attack> seen = new HashSet<>();
        for (int i = 0; i < 20; i++) seen.add(sequence.next(false, 3, true, 2));
        assertEquals(Set.of(SWEEP, HANDS, BREATH), seen);
        for (int i = 0; i < 20; i++) {
            assertNotEquals(HANDS, sequence.next(false, 3, false, 2));
            assertNotEquals(BREATH, sequence.next(false, 3, true, 0));
            assertNotEquals(SWEEP, sequence.next(false, 5.1, true, 2));
        }
        assertEquals(SWEEP, sequence.next(false, 5, false, 0));
        assertNull(sequence.next(false, 9, false, 0));
    }
}
