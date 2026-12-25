package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerBird;
import net.minecraft.server.level.ServerLevel;

/** Cuco: o pássaro sai do rosto em linha reta. Rebatido, volta e o atordoa. */
public class CuckooShot implements WakerAttack {
    private static final int REST = 20;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.CUCKOO);
        boss.faceTarget();
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick == 0 && boss.target() != null) {
            WakerBird.launch(level, boss, boss.target());
            boss.playSound(SomniumSounds.of("entity.waker.cuckoo"), 2, 1);
        }
        return tick < REST;
    }
}
