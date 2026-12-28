package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import dev.somnium.boss.waker.RollingGear;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import net.minecraft.server.level.ServerLevel;

/** Engrenagens: três rodas saem em leque e quicam no parapeito. Elas seguem rolando depois que ele já faz outra coisa. */
public class Gears implements WakerAttack {
    private static final int REST = 20;
    private static final float SPREAD = 40;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.GEARS);
        boss.faceTarget();
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            for (int i = -1; i <= 1; i++) RollingGear.roll(level, boss, boss.getYRot() + i * SPREAD);
            boss.playSound(SomniumSounds.of("entity.waker.gears"), 1.5F, 1);
        }
        return tick < REST;
    }
}
