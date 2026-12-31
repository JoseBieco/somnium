package dev.somnium.boss.sandman.attack;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.sandman.CourtLayout;
import dev.somnium.boss.sandman.SandWave;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Maré: a areia movediça atravessa o pátio de um lado ao outro. Quem está um bloco acima do piso não a sente. */
public class Tide implements SandmanAttack {
    private static final double SPEED = 0.5, BAND = 5, HIGH = 0.6;
    private static final int SLOW_TICKS = 20;

    private final Set<Entity> struck = new HashSet<>();
    private Direction way = Direction.NORTH;
    private @Nullable SandWave wave;

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        if (tick == -dev.somnium.boss.sandman.SandmanRules.EARLY) way = Direction.Plane.HORIZONTAL.getRandomDirection(boss.getRandom());
        if (tick % 2 == 0) line(boss, level, -CourtLayout.HALF + 0.5 + Math.floorMod(tick, 20) * 0.15);
    }

    /** Uma fileira de lado a lado, a {@code along} do meio. */
    private void line(Sandman boss, ServerLevel level, double along) {
        Vec3 middle = boss.center().relative(way, along);
        for (double side = -15; side <= 15; side += 0.75) {
            Vec3 at = middle.relative(way.getClockWise(), side);
            boss.mark(level, ParticleTypes.WAX_ON, at.x, at.z, 1, 0.1);
        }
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.TIDE);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.tide"), 2, 1);
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        double front = -CourtLayout.HALF + SPEED * tick;
        if (wave == null) wave = SandWave.raise(level, boss, way);
        wave.advance(way, front, BAND);
        for (double back = 0; back < BAND; back += 2) {
            Vec3 middle = boss.center().relative(way, front - back);
            if (Math.abs(front - back) <= CourtLayout.HALF) for (int side = -15; side <= 15; side += 3) {
                Vec3 at = middle.relative(way.getClockWise(), side);
                Sandman.signal(level, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SAND.defaultBlockState()), at.x, at.y + 0.2 + 0.25 * Math.sin(Math.PI * back / BAND), at.z, 5, 1, 0.1, 0.4, 0);
            }
        }
        if (tick % 12 == 0) boss.playSound(SomniumSounds.of("entity.sandman.wave"), 2, 1);
        for (var player : boss.targets()) {
            Vec3 out = player.position().subtract(boss.center());
            double along = out.x * way.getStepX() + out.z * way.getStepZ();
            if (along > front || along < front - BAND || out.y > HIGH || !CourtLayout.isInside(boss.hub().getBlockPos(), player.position())) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 1, true, false));
            if (struck.add(player)) boss.strikeWithSand(level, player, Attack.TIDE);
        }
        return front - BAND < CourtLayout.HALF;
    }

    @Override
    public void stop(Sandman boss) { if (wave != null) wave.discard(); }
}
