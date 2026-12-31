package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Guarda-chuvada: uma estocada em linha reta. A linha para de seguir o alvo um instante antes. */
public class Lunge implements SandmanAttack {
    private static final int AIM = 12, REST = 14;
    private static final double REACH = 7.5, HALF_WIDTH = 1.1, HIGH = 4;

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        Vec3 ahead = Vec3.directionFromRotation(0, boss.getYRot());
        for (double far = 1; far <= REACH; far += 0.5) for (int side = -1; side <= 1; side += 2) boss.mark(level, ParticleTypes.WAX_ON, boss.getX() + ahead.x * far - ahead.z * side * HALF_WIDTH, boss.getZ() + ahead.z * far + ahead.x * side * HALF_WIDTH, 1, 0);
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.LUNGE);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.draw"), 1.5F, 1);
        if (tick < AIM) boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        boss.playSound(SomniumSounds.of("entity.sandman.thrust"), 1.5F, 1);
        Vec3 ahead = Vec3.directionFromRotation(0, boss.getYRot());
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(boss.position());
            double far = way.x * ahead.x + way.z * ahead.z, side = way.z * ahead.x - way.x * ahead.z;
            if (far > -0.5 && far <= REACH && Math.abs(side) <= HALF_WIDTH && way.y < HIGH) boss.strike(level, player, Attack.LUNGE);
        }
        return true;
    }
}
