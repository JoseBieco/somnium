package dev.somnium.entity;

import static dev.somnium.entity.FireflyGuide.Target.NONE;
import static dev.somnium.entity.FireflyGuide.Target.PORTAL;
import static dev.somnium.entity.FireflyGuide.Target.STRUCTURE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalDouble;

import org.junit.jupiter.api.Test;

class FireflyGuideTest {
    @Test
    void longeDoPortalGuiaAoPortal() {
        assertEquals(PORTAL, FireflyGuide.pick(300, OptionalDouble.empty()));
        assertEquals(PORTAL, FireflyGuide.pick(64, OptionalDouble.of(100)));
    }

    @Test
    void pertoDoPortalGuiaAEstruturaNoAlcance() {
        assertEquals(STRUCTURE, FireflyGuide.pick(63.9, OptionalDouble.of(512)));
        assertEquals(NONE, FireflyGuide.pick(63.9, OptionalDouble.of(513)));
        assertEquals(NONE, FireflyGuide.pick(63.9, OptionalDouble.empty()));
    }
}
