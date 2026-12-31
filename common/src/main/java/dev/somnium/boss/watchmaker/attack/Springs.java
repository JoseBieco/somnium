package dev.somnium.boss.watchmaker.attack;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.boss.watchmaker.FloorSpring;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Molas: oito armadilhas espalhadas em volta de onde ouviu alguém. */
public class Springs implements WatchmakerAttack {
    private static final int COUNT = 8, REST = 12, TRIES = 40;
    private static final double SPREAD = 8, APART = 2.6, AWAY = 1.6;

    private final List<Vec3> spots = new ArrayList<>();

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(Watchmaker.Act.SPRINGS);
            boss.playSound(SomniumSounds.of("entity.watchmaker.coil"), 1.5F, 1);
            for (int i = 0; i < TRIES && spots.size() < COUNT; i++) {
                double angle = boss.getRandom().nextDouble() * Math.PI * 2, far = AWAY + boss.getRandom().nextDouble() * SPREAD;
                Vec3 spot = boss.onFloor(boss.heard().add(Math.cos(angle) * far, 0, Math.sin(angle) * far));
                // Nem uma em cima da outra, nem dentro do banquinho, nem já embaixo de alguém.
                if (spots.stream().allMatch(other -> other.distanceTo(spot) > APART) && spot.distanceTo(boss.center()) > AWAY && boss.targets().stream().allMatch(player -> player.position().distanceTo(spot) > AWAY)) spots.add(spot);
            }
        }
        for (Vec3 spot : spots) boss.ring(level, ParticleTypes.WAX_ON, spot, 0.7);
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) for (Vec3 spot : spots) FloorSpring.set(level, boss, spot);
        return tick < REST;
    }
}
