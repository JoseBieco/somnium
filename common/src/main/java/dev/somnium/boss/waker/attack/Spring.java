package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Mola: salta sobre o alvo. A marca o segue, para, e é ali que ele cai. */
public class Spring implements WakerAttack {
    private static final int AIM = 14, FLIGHT = 14, REST = 12;
    private static final double REACH = 2.8, HEIGHT = 6;

    private Vec3 from = Vec3.ZERO, spot = Vec3.ZERO;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.SPRING);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.waker.coil"), 1.5F, 1);
        if (tick < AIM && boss.target() != null) spot = boss.clamp(boss.target().position());
        else if (tick == 0) spot = boss.position();
        boss.face(spot);
        mark(boss, level);
    }

    private void mark(Waker boss, ServerLevel level) {
        for (int i = 0; i < 20; i++) {
            double angle = Math.PI * 2 * i / 20;
            Waker.signal(level, ParticleTypes.WAX_ON, spot.x + Math.cos(angle) * REACH, boss.floor() + 0.1, spot.z + Math.sin(angle) * REACH, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            from = boss.position();
            boss.playSound(SomniumSounds.of("entity.waker.jump"), 1.5F, 1);
        }
        if (tick < FLIGHT) {
            double part = (tick + 1) / (double) FLIGHT;
            boss.setPos(from.x + (spot.x - from.x) * part, boss.floor() + HEIGHT * 4 * part * (1 - part), from.z + (spot.z - from.z) * part);
            mark(boss, level);
            if (tick + 1 < FLIGHT) return true;
            boss.playSound(SomniumSounds.of("entity.waker.land"), 2, 1);
            level.sendParticles(ParticleTypes.CLOUD, spot.x, boss.floor() + 0.2, spot.z, 40, REACH / 2, 0.1, REACH / 2, 0.05);
            for (var player : boss.targets()) if (player.position().subtract(spot).horizontalDistance() <= REACH && (player.getY() < boss.floor() + 2 || player.onGround())) boss.strike(level, player, Attack.SPRING);
        }
        return tick < FLIGHT + REST;
    }

    @Override
    public void stop(Waker boss) { boss.land(); }
}
