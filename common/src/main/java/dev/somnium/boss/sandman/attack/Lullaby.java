package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/** Cantiga: senta e canta. Quem ouve ganha areia nos olhos, até alguém fazer barulho. */
public class Lullaby implements SandmanAttack {
    private static final int EVERY = 40, TICKS = 120, NOTE = 6;

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.SING);
        if (tick == 0) {
            boss.playSound(SomniumSounds.of("entity.sandman.hum"), 2, 1);
            for (var player : boss.targets()) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("somnium_insomnia_plane.sandman.noise"));
        }
        notes(boss, level, tick);
    }

    private static void notes(Sandman boss, ServerLevel level, int tick) {
        if (tick % NOTE == 0) Sandman.signal(level, ParticleTypes.NOTE, boss.getX(), boss.getY() + 2.6, boss.getZ(), 1, 0.8, 0.3, 0.8, 1);
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        notes(boss, level, tick);
        if (tick % EVERY == 0 && tick < TICKS) boss.playSound(SomniumSounds.of("entity.sandman.sing"), 2.5F, 1);
        if (tick % EVERY == 0 && tick < TICKS) for (var player : boss.targets()) boss.hub().grain(level, player);
        return tick + 1 < TICKS;
    }
}
