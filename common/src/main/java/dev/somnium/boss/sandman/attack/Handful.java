package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Punhado: um leque de areia. Só entra nos olhos de quem está olhando para ele. */
public class Handful implements SandmanAttack {
    private static final int AIM = 14, REST = 14;
    private static final double REACH = 8, WIDE = 0.8, HIGH = 5;

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        if (tick % 2 != 0) return;
        for (int side = -36; side <= 36; side += 6) {
            Vec3 ray = Vec3.directionFromRotation(0, boss.getYRot() + side);
            for (double far = Math.abs(side) == 36 ? 1.5 : REACH; far <= REACH; far += 0.8) boss.mark(level, ParticleTypes.WAX_ON, boss.getX() + ray.x * far, boss.getZ() + ray.z * far, 1, 0);
        }
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.HANDFUL);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.scoop"), 1.5F, 1);
        if (tick < AIM) boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        boss.playSound(SomniumSounds.of("entity.sandman.throw"), 1.5F, 1);
        Vec3 ahead = Vec3.directionFromRotation(0, boss.getYRot());
        for (double far = 1.5; far < REACH; far += 1) Sandman.signal(level, ParticleTypes.CLOUD, boss.getX() + ahead.x * far, boss.getY() + 1.5, boss.getZ() + ahead.z * far, 6, far * 0.25, 0.3, far * 0.25, 0.02);
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(boss.position()).multiply(1, 0, 1);
            double far = way.length();
            if (far > REACH || Math.abs(player.getY() - boss.getY()) > HIGH || far > 1.2 && way.dot(ahead) < WIDE * far) continue;
            if (SandmanRules.isFacing(player.getYRot(), -way.x, -way.z)) boss.strikeWithSand(level, player, Attack.HANDFUL);
        }
        return true;
    }
}
