package dev.somnium.test;

import java.util.Collection;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.storage.TagValueOutput;

/** A experiência no chão. O jogo às vezes junta orbes iguais numa só, que {@code getValue} conta uma vez. */
final class TestOrbs {
    private TestOrbs() {}

    static int sum(Collection<ExperienceOrb> orbs) {
        return orbs.stream().mapToInt(orb -> {
            var saved = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
            orb.saveWithoutId(saved);
            return orb.getValue() * saved.buildResult().getIntOr("Count", 0); // sem a chave, zero: o teste avisa se o nome mudar
        }).sum();
    }
}
