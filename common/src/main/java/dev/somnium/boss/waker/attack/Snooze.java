package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/** Só Mais Cinco Minutos: deita e recupera vida, até alguém bater num sino. */
public class Snooze implements WakerAttack {
    private static final int LONGEST = 200, EVERY = 10;
    private static final float PART = 0.01F;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.SNOOZE);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.waker.yawn"), 1.5F, 1);
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick % EVERY == 0) {
            if (tick % Waker.SNORE_EVERY == 0) boss.playSound(SomniumSounds.of("entity.waker.snore"), 1.2F, 1);
            boss.heal(boss.getMaxHealth() * PART);
            Waker.signal(level, ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 2, boss.getZ(), 5, 1, 0.5, 1, 0);
        }
        return tick < LONGEST;
    }
}
