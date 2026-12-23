package dev.somnium.boss;

import static dev.somnium.boss.FightRules.Attack.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.boss.FightRules.Attack;
import org.junit.jupiter.api.Test;

class FightRulesTest {
    @Test
    void fases() {
        assertEquals(1, FightRules.phase(350, 350));
        assertEquals(1, FightRules.phase(228, 350));
        assertEquals(2, FightRules.phase(227.5F, 350));
        assertEquals(2, FightRules.phase(106, 350));
        assertEquals(3, FightRules.phase(105, 350));
        for (int players = 1; players <= 6; players++) { // o piso de uma fase já é a fase seguinte, com qualquer vida
            float max = FightRules.maxHealth(players);
            assertEquals(2, FightRules.phase(FightRules.floorOf(1, max), max));
            assertEquals(3, FightRules.phase(FightRules.floorOf(2, max), max));
        }
    }

    @Test
    void vida() {
        float[] expected = {350, 350, 525, 700, 875, 1024};
        for (int players = 0; players < expected.length; players++) assertEquals(expected[players], FightRules.maxHealth(players));
        assertEquals(1024, FightRules.maxHealth(10));
    }

    @Test
    void piso() {
        assertEquals(227.5F, FightRules.floorOf(1, 350));
        assertEquals(105, FightRules.floorOf(2, 350), 0.001);
        assertEquals(0, FightRules.floorOf(3, 350));
    }

    @Test
    void intervalosEAvisos() {
        assertEquals(List.of(90, 70, 56), List.of(FightRules.interval(1), FightRules.interval(2), FightRules.interval(3)));
        int[] warnings = {16, 30, 24, 20, 20, 24, 20, 24};
        for (Attack attack : Attack.values()) assertEquals(warnings[attack.ordinal()], FightRules.warning(attack), attack.name());
    }

    private record At(int tick, Attack attack) {}

    private static List<At> play(int phase, int attacks, boolean clonesOut) {
        var sequence = new FightRules.Sequence();
        var log = new ArrayList<At>();
        for (int tick = 0; log.size() < attacks; tick++) {
            if (tick % FightRules.interval(phase) == 0) log.add(new At(tick, sequence.next(phase, clonesOut)));
            sequence.tick();
        }
        return log;
    }

    @Test
    void fase1() {
        var order = List.of(NEEDLES, WEB, NEEDLES, WEB, DIVE);
        var log = play(1, 20, false);
        for (int i = 0; i < log.size(); i++) assertEquals(order.get(i % 5), log.get(i).attack(), "ataque " + i);
    }

    private static void spaced(List<At> log, Attack attack, int cooldown) {
        var ticks = log.stream().filter(a -> a.attack() == attack).map(At::tick).toList();
        assertTrue(ticks.size() > 5, attack + " quase não saiu");
        for (int i = 1; i < ticks.size(); i++) {
            int gap = ticks.get(i) - ticks.get(i - 1);
            assertTrue(gap >= cooldown && gap < cooldown * 2, attack + " após " + gap);
        }
    }

    @Test
    void fase2() {
        var log = play(2, 500, false);
        assertEquals(CLONES, log.getFirst().attack());
        spaced(log, CLONES, 440);
        spaced(log, CALL, 600);
        assertTrue(log.stream().noneMatch(a -> a.attack() == SPIRAL || a.attack() == INVERSION || a.attack() == POCKETS));
        assertTrue(log.stream().anyMatch(a -> a.attack() == DIVE));
        assertTrue(play(2, 500, true).stream().noneMatch(a -> a.attack() == DIVE), "mergulho entregaria o verdadeiro");
    }

    @Test
    void fase3() {
        var log = play(3, 500, false);
        for (int i = 0; i < log.size(); i++) assertEquals(i % 4 == 3, log.get(i).attack() == SPIRAL, "ataque " + i);
        spaced(log, INVERSION, 360);
        spaced(log, POCKETS, 300);
        assertTrue(log.stream().noneMatch(a -> a.attack() == CLONES || a.attack() == CALL));
    }
}
