package dev.somnium.boss.watchmaker.attack;

import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Marteladas: três golpes, cada um onde quem fez barulho vai estar se seguir reto. */
public class Hammer implements WatchmakerAttack {
    private static final int BLOWS = 3, EVERY = 20, LOCK = 12, REST = 12;
    private static final double RADIUS = 1.7, SHORT = 1.6, LEAD = 0.8;

    private Vec3 spot = Vec3.ZERO;

    /** Aponta, desliza até perto e desce o martelo; {@code left} é quanto falta para o golpe. */
    private void aim(Watchmaker boss, ServerLevel level, int left) {
        if (left >= LOCK) spot = boss.onFloor(boss.heard().add(boss.heardStep().scale(LOCK * LEAD)));
        boss.turnTo(spot);
        Vec3 way = spot.subtract(boss.body().position()).multiply(1, 0, 1);
        if (left <= LOCK && way.length() > SHORT) boss.slide(boss.clamp(spot.subtract(way.normalize().scale(SHORT))), left);
        boss.ring(level, ParticleTypes.WAX_ON, spot, RADIUS);
    }

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(Watchmaker.Act.HAMMER);
            boss.playSound(SomniumSounds.of("entity.watchmaker.lift"), 1.5F, 1);
        }
        aim(boss, level, WatchmakerRules.warning(Attack.HAMMER) - tick);
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        if (tick % EVERY == 0 && tick / EVERY < BLOWS) blow(boss, level);
        if (tick >= (BLOWS - 1) * EVERY) return tick < (BLOWS - 1) * EVERY + REST;
        int left = EVERY - tick % EVERY;
        if (left <= WatchmakerRules.warning(Attack.HAMMER)) aim(boss, level, left);
        return true;
    }

    private void blow(Watchmaker boss, ServerLevel level) {
        level.playSound(null, spot.x, spot.y, spot.z, SomniumSounds.of("entity.watchmaker.strike"), boss.getSoundSource(), 1.5F, 1);
        Watchmaker.signal(level, ParticleTypes.CRIT, spot.x, boss.floor() + 0.3, spot.z, 25, 0.7, 0.2, 0.7, 0.3);
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(spot);
            if (way.horizontalDistance() <= RADIUS && way.y < WatchmakerRules.TOP) boss.strike(level, player, Attack.HAMMER);
        }
    }
}
