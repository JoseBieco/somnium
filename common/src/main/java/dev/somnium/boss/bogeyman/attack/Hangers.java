package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.ThrownHanger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Arranca três cabides das costelas e os lança em leque. Eles voltam. */
public final class Hangers implements BogeymanAttack {
    private static final int COUNT = 3, LOCK = 16, RECOVER_TICKS = 16;
    private static final float SPREAD = 0.3F;

    private Vec3 aim = Vec3.ZERO;

    @Override
    public void warn(Bogeyman boss, int tick) {
        boss.show(Bogeyman.Act.THROW);
        var target = boss.target();
        if (target != null && tick <= LOCK) aim = target.getBoundingBox().getCenter();
        boss.face(aim);
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (tick == 0 && boss.level() instanceof ServerLevel level) {
            boss.playSound(Bogeyman.sound("throw"), 2, 1);
            Vec3 chest = boss.position().add(0, 1.1, 0), way = aim.subtract(chest);
            for (int i = 0; i < COUNT; i++) ThrownHanger.fling(level, boss, chest, way.yRot((i - 1) * SPREAD));
        }
        return tick < RECOVER_TICKS;
    }
}
