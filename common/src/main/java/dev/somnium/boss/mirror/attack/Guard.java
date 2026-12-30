package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Guarda: espera o golpe para devolvê-lo. Vira devagar, e por trás está aberto. */
public class Guard implements DoubleAttack {
    private static final int HOLD = 40;
    private static final float SLOW = 2.5F;

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(TheDouble.Act.DAZED);
            boss.playSound(SomniumSounds.of("entity.the_double.guard"), 1.5F, 1);
        }
        boss.faceTarget();
        glint(boss, level);
    }

    /** O brilho fica do lado que devolve. */
    private static void glint(TheDouble boss, ServerLevel level) {
        for (int i = -2; i <= 2; i++) {
            Vec3 at = boss.position().add(Vec3.directionFromRotation(0, boss.getYRot() + i * 35));
            TheDouble.signal(level, ParticleTypes.END_ROD, at.x, at.y + 1.1, at.z, 1, 0, 0.35, 0, 0);
        }
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) boss.show(TheDouble.Act.GUARD);
        if (boss.target() != null) boss.face(boss.target().position(), SLOW);
        if (tick % 3 == 0) glint(boss, level);
        return tick < HOLD;
    }
}
