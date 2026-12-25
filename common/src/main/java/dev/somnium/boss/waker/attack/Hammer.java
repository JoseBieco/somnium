package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Martelada: um anel cresce pelo piso. Quem está no ar quando ele passa não sente. */
public class Hammer implements WakerAttack {
    private static final double SPEED = 0.45, REACH = 10, THICK = 0.6, JUMP = 0.4;

    private final Set<Entity> struck = new HashSet<>();

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.HAMMER);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.waker.raise"), 1.5F, 1);
        boss.faceTarget();
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.waker.hammer"), 2, 1);
        double radius = SPEED * (tick + 1);
        Vec3 middle = boss.position();
        for (int i = 0, n = (int) (radius * 5); i < n; i++) {
            double angle = Math.PI * 2 * i / n;
            Waker.signal(level, ParticleTypes.CLOUD, middle.x + Math.cos(angle) * radius, middle.y + 0.15, middle.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
        for (var player : boss.targets())
            if (Math.abs(player.position().subtract(middle).horizontalDistance() - radius) <= THICK && player.getY() < middle.y + JUMP && struck.add(player)) boss.strike(level, player, Attack.HAMMER);
        return radius < REACH;
    }
}
