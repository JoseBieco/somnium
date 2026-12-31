package dev.somnium.boss.watchmaker.attack;

import dev.somnium.boss.watchmaker.DrawerWatch;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Gavetas: cinco reloginhos caem em volta do último som. */
public class Drawers implements WatchmakerAttack {
    private static final int COUNT = 5, EVERY = 4, REST = 14;
    private static final double SPREAD = 4.5, HIGH = 7;

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            boss.show(Watchmaker.Act.DRAWERS);
            boss.playSound(SomniumSounds.of("entity.watchmaker.drawer"), 1.5F, 1);
        }
        boss.turnTo(boss.heard());
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        if (tick % EVERY == 0 && tick / EVERY < COUNT) {
            double angle = Math.PI * 2 * (tick / EVERY) / COUNT + boss.getRandom().nextDouble(), far = 1 + boss.getRandom().nextDouble() * SPREAD;
            Vec3 spot = boss.onFloor(boss.heard().add(Math.cos(angle) * far, 0, Math.sin(angle) * far));
            DrawerWatch.drop(level, boss, spot.add(0, HIGH, 0));
        }
        return tick < COUNT * EVERY + REST;
    }
}
