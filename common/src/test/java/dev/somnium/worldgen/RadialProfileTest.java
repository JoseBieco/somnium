package dev.somnium.worldgen;

import static dev.somnium.worldgen.RadialProfile.abyssShare;
import static dev.somnium.worldgen.RadialProfile.nightmareChance;
import static dev.somnium.worldgen.RadialProfile.pick;
import static dev.somnium.worldgen.RadialProfile.toUniform;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class RadialProfileTest {
    @Test
    void bordas() {
        assertEquals(0.0, nightmareChance(0));
        assertEquals(0.0, nightmareChance(600));
        assertEquals(0.425, nightmareChance(900), 1e-9);
        assertEquals(0.85, nightmareChance(1200), 1e-9);
        assertEquals(0.85, nightmareChance(9000), 1e-9);
        assertEquals(0.0, abyssShare(1000));
        assertEquals(0.70 / 3, abyssShare(1200), 1e-9);
        assertEquals(0.70, abyssShare(1600), 1e-9);
    }

    @Test
    void nuncaPesadeloPerto() {
        for (double r = 0; r <= 600; r += 1)
            assertTrue(pick(r, 0.0, 0.0, 0.3).value < 0, "Pesadelo em r=" + r);
    }

    @Test
    void escolheAsQuatroZonas() {
        assertEquals(RadialProfile.Zone.CLOUDGROVE, pick(2000, 0.9, 0.0, 0.49));
        assertEquals(RadialProfile.Zone.LAVENDER, pick(2000, 0.9, 0.0, 0.5));
        assertEquals(RadialProfile.Zone.ABYSS, pick(2000, 0.84, 0.69, 0.0));
        assertEquals(RadialProfile.Zone.PARALYSIS, pick(2000, 0.84, 0.71, 0.0));
    }

    @Test
    void uniformiza() {
        Random random = new Random(42);
        int n = 400_000;
        double[] targets = {0.15, 0.425, 0.85};
        int[] below = new int[targets.length];
        for (int i = 0; i < n; i++) {
            double u = toUniform(random.nextGaussian() * 0.4, 0.4);
            for (int t = 0; t < targets.length; t++) if (u < targets[t]) below[t]++;
        }
        for (int t = 0; t < targets.length; t++) assertEquals(targets[t], below[t] / (double) n, 0.005);
    }
}
