package dev.somnium.boss.waker.attack;

import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;

/** Dar Corda: a chave gira, e ele acelera. Batida antes disso, ela gira ao contrário. */
public class Wind implements WakerAttack {
    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.WIND);
        if (tick % 5 == 0) boss.playSound(SoundEvents.SPYGLASS_USE, 1.5F, 0.6F + tick * 0.015F);
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        boss.haste(WakerRules.HASTE_TICKS);
        return false;
    }
}
