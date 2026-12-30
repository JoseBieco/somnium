package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Investida: aponta, e corre em linha reta com a cópia da arma. */
public class Charge implements DoubleAttack {
    private static final int LOCK = 10, DASH = 8, REST = 16;
    private static final double LENGTH = 10, WIDE = 1.2;

    private final java.util.Set<ServerPlayer> struck = new java.util.HashSet<>();
    private Vec3 end = Vec3.ZERO;

    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) {
            end = boss.position(); // pode não haver mais ninguém para mirar
            boss.show(TheDouble.Act.READY);
            boss.playSound(SomniumSounds.of("entity.the_double.ready"), 1.5F, 1);
        }
        if (tick <= LOCK && boss.target() != null) {
            Vec3 way = boss.target().position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            end = boss.onSide(boss.position().add(way.scale(LENGTH)));
        }
        boss.face(end);
        boss.line(level, ParticleTypes.WAX_ON, boss.position(), end);
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(TheDouble.Act.CHARGE);
            boss.playSound(SomniumSounds.of("entity.the_double.charge"), 1.5F, 1);
        }
        if (tick >= DASH) {
            if (tick == DASH) boss.show(TheDouble.Act.WALK);
            return tick < DASH + REST;
        }
        boss.glide(end, DASH - tick);
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(boss.position());
            if (way.horizontalDistance() <= WIDE && way.y < DoubleRules.TOP && !struck.contains(player) && boss.strike(level, player, Attack.CHARGE)) struck.add(player);
        }
        return true;
    }
}
