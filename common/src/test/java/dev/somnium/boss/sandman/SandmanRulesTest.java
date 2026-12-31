package dev.somnium.boss.sandman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Random;

import dev.somnium.boss.sandman.SandmanRules.Attack;
import org.junit.jupiter.api.Test;

class SandmanRulesTest {
    @Test
    void vida() {
        assertEquals(SandmanRules.maxHealth(1), SandmanRules.maxHealth(0));
        assertEquals(SandmanRules.maxHealth(1) * 1.5F, SandmanRules.maxHealth(2));
        assertEquals(1024, SandmanRules.maxHealth(40));
    }

    @Test
    void quintoGraoFazCochilar() {
        var eyes = new SandyEyes();
        for (int i = 1; i <= 4; i++) {
            assertFalse(eyes.add());
            assertEquals(i, eyes.grains());
        }
        assertTrue(eyes.add());
        assertEquals(0, eyes.grains());
        assertTrue(eyes.isNapping());
        assertFalse(eyes.add(), "a areia não entra em olho fechado");
        assertEquals(0, eyes.grains());
    }

    @Test
    void cochiloAcabaSozinhoEPularEncurta() {
        var still = napping();
        for (int i = 0; i < 59; i++) still.tick(false, false);
        assertTrue(still.isNapping());
        still.tick(false, false);
        assertFalse(still.isNapping());
        var jumping = napping();
        int ticks = 0;
        while (jumping.isNapping()) jumping.tick(ticks++ % 4 < 2, false);
        assertTrue(ticks > 15 && ticks < 35, "acordou em " + ticks);
        var held = napping();
        ticks = 0;
        while (held.isNapping()) {
            held.tick(true, false);
            ticks++;
        }
        assertTrue(ticks > 50, "segurar o pulo não vale: " + ticks);
    }

    @Test
    void noCochiloNoMaximoOitoDeDano() {
        var eyes = napping();
        assertEquals(7, eyes.limit(7, 1));
        assertEquals(1, eyes.limit(5, 1));
        assertEquals(0, eyes.limit(5, 1));
        eyes.wake();
        assertEquals(5, eyes.limit(5, 1));
    }

    /** O jogo multiplica por 1,5 depois: 5 e mais 5 param em 8 ao todo. */
    @Test
    void noDificilOCochiloTambemParaEmOito() {
        var eyes = napping();
        float scale = SandmanRules.scale(true);
        assertEquals(8, (eyes.limit(5, scale) + eyes.limit(5, scale)) * scale, 0.001);
        assertEquals(0, eyes.limit(5, scale));
    }

    @Test
    void lavarComTresOuQuatroDaOlhosLimpos() {
        for (int grains = 0; grains <= 4; grains++) {
            var eyes = new SandyEyes();
            for (int i = 0; i < grains; i++) eyes.add();
            assertEquals(grains, eyes.wash());
            assertEquals(0, eyes.grains());
            assertEquals(grains >= 3, eyes.isClear());
        }
        var eyes = new SandyEyes();
        for (int i = 0; i < 3; i++) eyes.add();
        eyes.wash();
        for (int i = 0; i < 199; i++) eyes.tick(false, false);
        assertTrue(eyes.isClear());
        eyes.tick(false, false);
        assertFalse(eyes.isClear());
    }

    @Test
    void elmoDeVigiliaTiraUmGraoACadaDuzentosTicks() {
        var eyes = new SandyEyes();
        eyes.add();
        eyes.add();
        for (int i = 0; i < 200; i++) eyes.tick(false, true);
        assertEquals(1, eyes.grains());
        for (int i = 0; i < 400; i++) eyes.tick(false, false);
        assertEquals(1, eyes.grains());
    }

    @Test
    void deCostasAAreiaNaoEntra() {
        assertTrue(SandmanRules.isFacing(0, 0, 5)); // olha para o sul, e ele está ao sul
        assertFalse(SandmanRules.isFacing(180, 0, 5));
        assertTrue(SandmanRules.isFacing(-90, 5, 0));
        assertFalse(SandmanRules.isFacing(90, 5, 0));
        assertTrue(SandmanRules.isFacing(60, 0, 5));
        assertFalse(SandmanRules.isFacing(120, 0, 5));
    }

    @Test
    void soterraDuasVezes() {
        assertEquals(0, SandmanRules.buriesDue(61, 100));
        assertEquals(1, SandmanRules.buriesDue(60, 100));
        assertEquals(1, SandmanRules.buriesDue(31, 100));
        assertEquals(2, SandmanRules.buriesDue(30, 100));
    }

    @Test
    void nuncaDuasSeguidasNemMaisDeUmQuarto() {
        var random = new Random(3);
        var sequence = new SandmanRules.Sequence();
        var count = new EnumMap<Attack, Integer>(Attack.class);
        Attack last = null;
        for (int i = 0; i < 1000; i++) {
            Attack next = sequence.next(random::nextInt);
            assertNotEquals(last, next);
            assertNotEquals(Attack.BURY, next);
            count.merge(next, 1, Integer::sum);
            last = next;
        }
        assertEquals(8, count.size());
        assertTrue(count.values().stream().allMatch(n -> n > 80 && n < 200), count.toString());
    }

    @Test
    void todoPontoDoPatioTemUmAltoPerto() {
        for (double x = -15; x <= 15; x += 0.5) for (double z = -15; z <= 15; z += 0.5) {
            double nearest = Math.hypot(x, z);
            for (int side : new int[] {-1, 1}) for (int way : new int[] {-1, 1}) nearest = Math.min(nearest, Math.hypot(x - side * SandmanRules.FOUNTAIN, z - way * SandmanRules.FOUNTAIN) - 1);
            assertTrue(nearest <= SandmanRules.HIGH_REACH, x + ", " + z + ": " + nearest);
        }
    }

    private static SandyEyes napping() {
        var eyes = new SandyEyes();
        for (int i = 0; i < 5; i++) eyes.add();
        return eyes;
    }
}
