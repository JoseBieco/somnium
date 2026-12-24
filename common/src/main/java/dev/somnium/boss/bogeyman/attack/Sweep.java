package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** O braço passa por tudo que está à frente. Às costas dele, ninguém é atingido. */
public final class Sweep implements BogeymanAttack {
    private static final int RECOVER_TICKS = 16;

    @Override
    public void warn(Bogeyman boss, int tick) {
        boss.show(Bogeyman.Act.SWEEP);
        var target = boss.target();
        if (target != null && tick < 12) boss.face(target.position()); // depois disso, dá para sair de lado
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (tick == 0 && boss.level() instanceof ServerLevel level) {
            boss.playSound(Bogeyman.sound("swipe"), 1.5F, 1);
            Vec3 front = Vec3.directionFromRotation(0, boss.getYRot());
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(BogeymanRules.SWEEP_REACH, 0, BogeymanRules.SWEEP_REACH), player -> player.isAlive() && !player.isSpectator())) {
                Vec3 to = player.position().subtract(boss.position());
                if (to.horizontalDistance() <= BogeymanRules.SWEEP_REACH && to.x * front.x + to.z * front.z > 0 && boss.reaches(player))
                    player.hurtServer(level, boss.damageSources().mobAttack(boss), BogeymanRules.damage(Attack.SWEEP));
            }
            for (int i = -3; i <= 3; i++) {
                Vec3 at = boss.position().add(front.yRot(i * 0.4F).scale(3.5));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y + 1.2, at.z, 1, 0, 0, 0, 0);
            }
        }
        return tick < RECOVER_TICKS;
    }
}
