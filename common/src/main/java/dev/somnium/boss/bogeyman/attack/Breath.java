package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Apaga os abajures mais próximos e as luzes de jogador em volta. */
public final class Breath implements BogeymanAttack {
    private static final int RECOVER_TICKS = 20;

    @Override
    public void warn(Bogeyman boss, int tick) {
        boss.show(Bogeyman.Act.BREATH);
        if (!(boss.level() instanceof ServerLevel level)) return;
        Vec3 mouth = boss.getEyePosition();
        level.sendParticles(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z, 0, (level.getRandom().nextDouble() - 0.5) * 0.4, 0.1, (level.getRandom().nextDouble() - 0.5) * 0.4, 1);
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (tick == 0 && boss.level() instanceof ServerLevel level) {
            boss.playSound(Bogeyman.sound("blow"), 2, 1);
            boss.blowOut(level);
            Vec3 at = boss.position();
            level.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y + 1.5, at.z, 60, 2.5, 0.8, 2.5, 0.15);
        }
        return tick < RECOVER_TICKS;
    }
}
