package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.GlassShard;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Sua flecha: atira duas vezes, como quem ele reflete atirou nesta luta. */
public class Shot implements DoubleAttack {
    private static final int LOCK = 6, AGAIN = 16, REST = 14;
    private static final double SPEED = 1.5, CHEST = 1.3, LENGTH = 16;

    private Vec3 way = Vec3.ZERO;

    private void aim(TheDouble boss, ServerLevel level, int left) {
        if (left > LOCK && boss.target() != null) way = boss.target().position().add(0, 1, 0).subtract(boss.position().add(0, CHEST, 0)).normalize();
        boss.face(boss.position().add(way));
        boss.line(level, ParticleTypes.CRIT, boss.position(), boss.position().add(way.multiply(1, 0, 1).scale(LENGTH)));
    }

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(TheDouble.Act.AIM);
            boss.playSound(SomniumSounds.of("entity.the_double.draw"), 1.5F, 1);
        }
        aim(boss, level, DoubleRules.warning(Attack.SHOT) - tick);
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0 || tick == AGAIN) {
            boss.playSound(SomniumSounds.of("entity.the_double.shoot"), 1.5F, 1);
            GlassShard.fly(level, boss, boss.position().add(0, CHEST, 0), way, SPEED, Attack.SHOT);
        } else if (tick < AGAIN) aim(boss, level, AGAIN - tick);
        return tick < AGAIN + REST;
    }
}
