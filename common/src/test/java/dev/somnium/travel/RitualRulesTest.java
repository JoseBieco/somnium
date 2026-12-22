package dev.somnium.travel;

import static dev.somnium.travel.RitualRules.canBegin;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RitualRulesTest {
    @Test
    void precisaDeTresDiasFocoEOverworld() {
        assertFalse(canBegin(true, 71_999, true));
        assertTrue(canBegin(true, 72_000, true));
        assertFalse(canBegin(true, 72_000, false));
        assertFalse(canBegin(false, 72_000, true));
    }
}
