package dev.somnium.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NoiseRulesTest {
    @Test
    void raioDeCadaJeitoDeAndar() {
        assertEquals(12, NoiseRules.radius(false, true, true), "correndo");
        assertEquals(12, NoiseRules.radius(false, false, true), "pulando no lugar");
        assertEquals(6, NoiseRules.radius(false, true, false), "andando");
        assertEquals(0, NoiseRules.radius(false, false, false), "parado");
        assertEquals(0, NoiseRules.radius(true, true, false), "agachado");
        assertEquals(0, NoiseRules.radius(true, true, true), "pulando agachado");
    }
}
