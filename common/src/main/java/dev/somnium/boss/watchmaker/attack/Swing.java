package dev.somnium.boss.watchmaker.attack;

import java.util.HashMap;
import java.util.Map;

import dev.somnium.boss.watchmaker.GreatPendulum;
import dev.somnium.boss.watchmaker.RoseLayout;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.entity.TowerPendulum;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Pêndulo: desce, se alinha com o último som e cruza a arena três vezes no mesmo eixo. */
public class Swing implements WatchmakerAttack {
    private static final int PASSES = 3, PASS = 30, AIM = 22;
    private static final double HALF_WIDTH = 1.4, HIGH = 2.6, REACH = TowerPendulum.BOB;

    private final Map<ServerPlayer, Integer> struck = new HashMap<>();
    private Vec3 pivot = Vec3.ZERO;

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        GreatPendulum pendulum = boss.pendulum();
        if (tick == 0) {
            boss.show(Watchmaker.Act.PENDULUM);
            boss.playSound(SomniumSounds.of("entity.watchmaker.crank"), 2, 1);
            pendulum.setYRot(boss.getRandom().nextInt(4) * 45);
        }
        if (tick <= AIM) {
            Vec3 way = boss.heard().subtract(boss.center()), side = pendulum.side();
            pivot = boss.center().add(way.subtract(side.scale(way.dot(side))).multiply(1, 0, 1)).add(0, RoseLayout.PIVOT - RoseLayout.DROP, 0);
        }
        double done = Math.min(1, (tick + 1.0) / AIM);
        pendulum.hold(pendulum.position().lerp(pivot, done), GreatPendulum.SWING * Math.min(1, (tick + 1.0) / WatchmakerRules.warning(Attack.PENDULUM)));
        line(boss, level, pendulum);
    }

    private void line(Watchmaker boss, ServerLevel level, GreatPendulum pendulum) {
        Vec3 side = pendulum.side();
        for (double far = -RoseLayout.HALF; far <= RoseLayout.HALF; far += 0.8) for (int edge = -1; edge <= 1; edge += 2) {
            Vec3 spot = pivot.add(side.scale(far)).add(-side.z * edge * HALF_WIDTH, 0, side.x * edge * HALF_WIDTH);
            if (RoseLayout.isInside(boss.hub().getBlockPos(), new Vec3(spot.x, boss.floor(), spot.z))) Watchmaker.signal(level, ParticleTypes.WAX_ON, spot.x, boss.floor() + 0.12, spot.z, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        GreatPendulum pendulum = boss.pendulum();
        pendulum.hold(pivot, GreatPendulum.SWING * Math.cos(Math.PI * tick / PASS));
        if (tick % PASS == 4) level.playSound(null, boss.hub().getBlockPos(), SomniumSounds.of("entity.watchmaker.swoosh"), boss.getSoundSource(), 2, 1);
        if (tick % 4 == 0) line(boss, level, pendulum);
        Vec3 bob = pendulum.bob(), side = pendulum.side();
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(bob);
            double across = Math.abs(way.x * -side.z + way.z * side.x), along = Math.abs(way.dot(side));
            boolean touches = player.getY() < bob.y + HIGH - REACH && player.getY() + player.getBbHeight() > bob.y - REACH;
            if (across > HALF_WIDTH || along > REACH || !touches || struck.getOrDefault(player, -1) == tick / PASS) continue;
            struck.put(player, tick / PASS);
            if (boss.strike(level, player, Attack.PENDULUM)) player.knockback(1, bob.x - player.getX(), bob.z - player.getZ(), boss.damageSources().mobAttack(boss), WatchmakerRules.damage(Attack.PENDULUM));
        }
        return tick < PASSES * PASS;
    }
}
