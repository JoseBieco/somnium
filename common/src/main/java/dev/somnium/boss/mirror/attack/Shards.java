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

/** Estilhaços: um leque de cacos na direção de quem ele reflete. A mira se fecha antes do disparo. */
public class Shards implements DoubleAttack {
    private static final int LOCK = 14, REST = 10, EACH_SIDE = 2;
    private static final double SPEED = 0.7, SPREAD = Math.toRadians(16), CHEST = 1.2, LENGTH = 14;

    private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.the_double.crack"), 1.5F, 1);
        if (tick <= LOCK) {
            from = boss.position();
            if (boss.reflected() != null) way = boss.reflected().position().subtract(from).multiply(1, 0, 1).normalize();
        }
        for (int i = -EACH_SIDE; i <= EACH_SIDE; i++) boss.line(level, ParticleTypes.END_ROD, from, from.add(turned(i).scale(LENGTH * tick / DoubleRules.warning(Attack.SHARDS))));
    }

    private Vec3 turned(int step) { return way.yRot((float) (step * SPREAD)); }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        level.playSound(null, from.x, from.y + 1, from.z, SomniumSounds.of("entity.the_double.shards"), boss.getSoundSource(), 1.5F, 1);
        for (int i = -EACH_SIDE; i <= EACH_SIDE; i++) GlassShard.fly(level, boss, from.add(0, CHEST, 0), turned(i), SPEED, Attack.SHARDS);
        return true;
    }
}
