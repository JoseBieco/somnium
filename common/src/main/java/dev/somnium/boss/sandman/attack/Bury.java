package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/** Soterrar: enterra as quatro fontes. */
public class Bury implements SandmanAttack {
    private static final int REST = 20;

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.BURY);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.shovel"), 2, 1);
        if (tick % 4 == 0) for (var fountain : dev.somnium.boss.sandman.CourtLayout.fountains(boss.hub().getBlockPos())) Sandman.signal(level, ParticleTypes.WHITE_ASH, fountain.getX() + 0.5, fountain.getY() + 2, fountain.getZ() + 0.5, 10, 0.6, 0.6, 0.6, 0);
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.hub().bury(level);
            boss.playSound(SomniumSounds.of("entity.sandman.bury"), 2, 1);
        }
        return tick < REST;
    }
}
