package dev.somnium.boss.waker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Random;

import dev.somnium.boss.waker.WakerRules.Attack;
import org.junit.jupiter.api.Test;

class WakerRulesTest {
    @Test
    void vida() {
        assertEquals(600, WakerRules.maxHealth(0));
        assertEquals(600, WakerRules.maxHealth(1));
        assertEquals(900, WakerRules.maxHealth(2));
        assertEquals(1024, WakerRules.maxHealth(40));
    }

    @Test
    void compasso() {
        assertEquals(20, WakerRules.pulse(300, 300));
        assertEquals(20, WakerRules.pulse(150, 300));
        assertEquals(15, WakerRules.pulse(149, 300));
        for (int period : new int[] {15, 20}) {
            for (int off = -3; off <= 3; off++) assertTrue(WakerRules.onBeat(Math.floorMod(off, period), period), off + " de " + period);
            assertFalse(WakerRules.onBeat(4, period));
            assertFalse(WakerRules.onBeat(period - 4, period));
        }
    }

    @Test
    void bonusNaoSoma() {
        assertEquals(10, WakerRules.dealt(10, false, false));
        assertEquals(15, WakerRules.dealt(10, true, false));
        assertEquals(15, WakerRules.dealt(10, false, true));
        assertEquals(15, WakerRules.dealt(10, true, true));
    }

    @Test
    void sestas() {
        assertEquals(0, WakerRules.snoozesDue(151, 300));
        assertEquals(1, WakerRules.snoozesDue(150, 300));
        assertEquals(2, WakerRules.snoozesDue(75, 300));
    }

    @Test
    void nuncaDuasSeguidas() {
        var random = new Random(3);
        var sequence = new WakerRules.Sequence();
        var count = new EnumMap<Attack, Integer>(Attack.class);
        Attack last = null;
        for (int i = 0; i < 1000; i++) {
            Attack next = sequence.next(random::nextInt);
            assertNotEquals(last, next);
            assertNotEquals(Attack.SNOOZE, next);
            count.merge(next, 1, Integer::sum);
            last = next;
        }
        assertEquals(7, count.size());
        count.forEach((attack, n) -> assertTrue(n < 250 && n > 60, attack + ": " + n));
    }

    @Test
    void ponteiroPassaPorCima() {
        assertTrue(WakerRules.swept(350, 10, 0, 1));
        assertTrue(WakerRules.swept(10, 350, 0, 1));
        assertTrue(WakerRules.swept(20, 23, 24, 2));
        assertFalse(WakerRules.swept(20, 23, 27, 2));
        assertFalse(WakerRules.swept(20, 23, 200, 2));
    }

    @Test
    void horas() {
        assertEquals(0, WakerRules.hour(0, -5)); // norte: doze
        assertEquals(3, WakerRules.hour(5, 0));
        assertEquals(6, WakerRules.hour(0, 5));
        assertEquals(9, WakerRules.hour(-5, 0));
        for (int step : WakerRules.STEPS) {
            var seen = new HashSet<Integer>();
            for (int i = 0; i < 12; i++) seen.add(WakerRules.hourAt(4, step, i));
            assertEquals(12, seen.size());
        }
    }
}
