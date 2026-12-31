package dev.somnium.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.somnium.boss.AwakenedRules.Borrow;
import org.junit.jupiter.api.Test;

class AwakenedRulesTest {
    private static final float MAX = AwakenedRules.maxHealth(1);

    @Test
    void vida() {
        assertEquals(430, MAX);
        assertEquals(860, AwakenedRules.maxHealth(3));
        assertEquals(1024, AwakenedRules.maxHealth(5));
    }

    @Test
    void cadaPesadeloNaVidaDele() {
        float[] at = {365.5F, 279.5F, 193.5F, 129, 51.6F};
        for (Borrow borrow : Borrow.values()) assertEquals(at[borrow.ordinal()], AwakenedRules.floorOf(borrow.ordinal(), MAX), 0.01);
        assertEquals(0, AwakenedRules.floorOf(Borrow.values().length, MAX));
    }

    /** O golpe mais forte do mundo para no pesadelo seguinte, sempre. */
    @Test
    void nenhumGolpePulaUmPesadelo() {
        float health = MAX;
        for (int done = 0; done < Borrow.values().length; done++) {
            health = Math.max(health - 10_000, AwakenedRules.floorOf(done, MAX));
            assertTrue(AwakenedRules.isDue(done, health, MAX), "não chegou ao " + done);
        }
    }

    @Test
    void retomadaPelaVida() {
        assertEquals(0, AwakenedRules.done(MAX, MAX));
        assertEquals(0, AwakenedRules.done(AwakenedRules.floorOf(0, MAX), MAX)); // ia começar
        assertEquals(1, AwakenedRules.done(360, MAX));
        assertEquals(3, AwakenedRules.done(180, MAX));
        assertEquals(5, AwakenedRules.done(10, MAX));
    }

    @Test
    void aVoltaNaoDesfazUmPesadelo() {
        assertEquals(129, AwakenedRules.turnedBack(100, 200, MAX), 0.01);
        assertEquals(120, AwakenedRules.turnedBack(100, 120, MAX), 0.01);
        assertEquals(100, AwakenedRules.turnedBack(100, 90, MAX), 0.01);
    }
}
