package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Sombra: afunda no piso, corre até as costas de alguém e sai golpeando. Quem o encara na saída apara. */
public class Shadow implements DoubleAttack {
    private static final int SUNK = 6, LOCK = 20, REST = 18, PARRIED_TICKS = 30;
    private static final double BEHIND = 1.8, RADIUS = 2.8, FACING = 0.35;

    private Vec3 spot = Vec3.ZERO;

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        int warning = DoubleRules.warning(Attack.SHADOW);
        if (tick == 0) {
            boss.show(TheDouble.Act.SINK);
            boss.playSound(SomniumSounds.of("entity.the_double.sink"), 1.5F, 1);
        }
        if (tick <= LOCK && boss.target() != null) spot = boss.onSide(boss.target().position().subtract(Vec3.directionFromRotation(0, boss.target().getYRot()).scale(BEHIND)));
        if (tick >= SUNK) boss.glide(spot, warning - tick);
        TheDouble.signal(level, ParticleTypes.SQUID_INK, boss.getX(), boss.floor() + 0.15, boss.getZ(), 8, 0.35, 0.02, 0.35, 0);
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        boss.show(TheDouble.Act.STRIKE);
        if (boss.target() != null) boss.face(boss.target().position(), 180);
        boss.playSound(SomniumSounds.of("entity.the_double.emerge"), 1.5F, 1);
        boolean seen = false;
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(boss.position());
            if (way.horizontalDistance() > RADIUS || way.y > DoubleRules.TOP) continue;
            Vec3 toBoss = way.multiply(-1, 0, -1).normalize();
            if (Vec3.directionFromRotation(0, player.getYRot()).dot(toBoss) > FACING) seen = true;
            else boss.strike(level, player, Attack.SHADOW);
        }
        if (!seen) return true;
        boss.playSound(SomniumSounds.of("entity.the_double.parry"), 2, 1);
        boss.stun(PARRIED_TICKS);
        return false;
    }
}
