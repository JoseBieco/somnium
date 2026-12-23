package dev.somnium.travel;

import static dev.somnium.travel.RitualRules.hintDue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InsomniaHintTest {
    @Test
    void umaVezPorDiaDepoisDeTresNoites() {
        assertFalse(hintDue(true, 48_000, false));
        assertFalse(hintDue(true, 71_999, false));
        assertTrue(hintDue(true, 72_000, false));
        assertFalse(hintDue(true, 72_001, false));
        assertTrue(hintDue(true, 96_000, false));
        assertFalse(hintDue(false, 72_000, false));
        assertFalse(hintDue(true, 72_000, true));
    }
}
