package dev.somnium.boss.waker.attack;

import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/** Só Mais Cinco Minutos: deita e recupera vida, até alguém bater num sino. */
public class Snooze implements WakerAttack {
    private static final int LONGEST = 200, EVERY = 10;
    private static final float PART = 0.01F;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) { boss.show(Waker.Act.SNOOZE); }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick % EVERY == 0) {
            boss.heal(boss.getMaxHealth() * PART);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 2, boss.getZ(), 5, 1, 0.5, 1, 0);
        }
        return tick < LONGEST;
    }
}
