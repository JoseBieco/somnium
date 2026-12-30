package dev.somnium.boss.watchmaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Random;

import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.boss.watchmaker.WatchmakerRules.Sign;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class WatchmakerRulesTest {
    @Test
    void vida() {
        assertEquals(WatchmakerRules.maxHealth(1), WatchmakerRules.maxHealth(0));
        assertEquals(WatchmakerRules.maxHealth(1) * 1.5F, WatchmakerRules.maxHealth(2));
        assertEquals(1024, WatchmakerRules.maxHealth(40));
    }

    /** Vinte segundos de calma e seis de aviso. */
    @Test
    void ritmoDaVolta() {
        assertFalse(WatchmakerRules.isTurnComing(399));
        assertTrue(WatchmakerRules.isTurnComing(400));
        assertTrue(WatchmakerRules.isTurnComing(519));
        assertFalse(WatchmakerRules.isTurnDue(519));
        assertTrue(WatchmakerRules.isTurnDue(520));
    }

    /** Instante não sai com nada no chão nem perto da Volta; o Pêndulo não disputa o dele com ela. */
    @Test
    void oQueNaoSaiPertoDaVolta() {
        assertTrue(WatchmakerRules.fits(Attack.INSTANT, 0, false));
        assertFalse(WatchmakerRules.fits(Attack.INSTANT, 0, true));
        assertFalse(WatchmakerRules.fits(Attack.INSTANT, 360, false));
        assertFalse(WatchmakerRules.fits(Attack.PENDULUM, 300, false));
        assertTrue(WatchmakerRules.fits(Attack.PENDULUM, 100, true));
        assertTrue(WatchmakerRules.fits(Attack.PINCER, 519, true));
    }

    @Test
    void nenhumAtaqueSeRepeteNemPassaDeUmQuarto() {
        var random = new Random(4);
        var sequence = new WatchmakerRules.Sequence();
        var count = new EnumMap<Attack, Integer>(Attack.class);
        Attack last = null;
        for (int i = 0; i < 4000; i++) {
            Attack next = sequence.next(random::nextInt, kind -> true);
            assertNotEquals(last, next);
            count.merge(last = next, 1, Integer::sum);
        }
        assertEquals(Attack.values().length, count.size());
        count.forEach((kind, n) -> assertTrue(n < 1000, kind + " " + n));
    }

    @Test
    void sorteioPulaOQueNaoCabe() {
        var random = new Random(5);
        var sequence = new WatchmakerRules.Sequence();
        for (int i = 0; i < 500; i++) assertNotEquals(Attack.INSTANT, sequence.next(random::nextInt, kind -> kind != Attack.INSTANT));
    }

    /** O Instante quase nunca cabe: quando enfim cabe, é a vez dele. */
    @Test
    void instanteAdiadoTemAVez() {
        for (int seed = 0; seed < 20; seed++) {
            var random = new Random(seed);
            var sequence = new WatchmakerRules.Sequence();
            for (int i = 0; i < 12; i++) sequence.next(random::nextInt, kind -> kind != Attack.INSTANT);
            assertEquals(Attack.INSTANT, sequence.next(random::nextInt, kind -> true));
        }
    }

    /** Doze fatias, três sinais: de qualquer ponto há um dos três a poucos passos. */
    @Test
    void sinaisDoPiso() {
        assertEquals(Sign.SUN, WatchmakerRules.sign(5, 0.5));
        assertEquals(Sign.MOON, WatchmakerRules.sign(4, 4));
        assertEquals(Sign.EYE, WatchmakerRules.sign(0.5, 5));
        for (Sign sign : Sign.values()) for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) {
            double best = 99;
            for (double a = -13; a <= 13; a += 0.5) for (double b = -13; b <= 13; b += 0.5) if (WatchmakerRules.sign(a, b) == sign) best = Math.min(best, Math.hypot(a - x, b - z));
            assertTrue(best < 8, sign + " a " + best + " de " + x + ", " + z);
        }
    }

    @Test
    void memoriaGuardaCemTicks() {
        var memory = new Memory();
        for (int i = 0; i < 40; i++) memory.record(new Vec3(i, 0, 0), 0, 0, 20, false);
        assertEquals(0, memory.oldest().at().x, "quem chegou agora volta ao primeiro ponto dele");
        for (int i = 40; i < 250; i++) {
            if (i == 200) memory.blow(new Memory.Blow(7, false, null));
            memory.record(new Vec3(i, 0, 0), i, 0, 20, i % 2 == 0);
        }
        List<Memory.Moment> all = memory.all();
        assertEquals(100, all.size());
        assertEquals(150, all.getFirst().at().x);
        assertEquals(249, all.getLast().at().x);
        for (var moment : all) assertEquals(moment.at().x == 200 ? 1 : 0, moment.blows().size());
        memory.clear();
        assertTrue(memory.isEmpty());
    }
}
