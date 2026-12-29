package dev.somnium.boss.watchmaker.attack;

import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.boss.watchmaker.WatchmakerRules.Sign;
import dev.somnium.boss.watchmaker.RoseLayout;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Vitral: o piso se acende em três sinais, e os cacos só poupam o que a lupa dele mostra. */
public class Glass implements WatchmakerAttack {
    private static final int REST = 16, SHARDS = 14;
    private static final double HIGH = 7;

    private Sign safe = Sign.SUN;

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            safe = Sign.values()[boss.getRandom().nextInt(Sign.values().length)];
            boss.show(Watchmaker.Act.GLASS);
            boss.playSound(SomniumSounds.of("entity.watchmaker.light"), 2, 1);
            boss.hub().light(true);
        }
        boss.turnLens(safe);
        boss.turnTo(boss.heard());
    }

    public Sign safe() { return safe; }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        Vec3 center = boss.center();
        for (int i = 0; i < SHARDS && tick < 6; i++) {
            double x = (boss.getRandom().nextDouble() * 2 - 1) * RoseLayout.HALF, z = (boss.getRandom().nextDouble() * 2 - 1) * RoseLayout.HALF;
            if (WatchmakerRules.sign(x, z) != safe) Watchmaker.signal(level, ParticleTypes.ENCHANTED_HIT, center.x + x, center.y + HIGH * (1 - tick / 6.0) + 0.3, center.z + z, 6, 0.3, 0.8, 0.3, 0.05);
        }
        if (tick > 0) return tick < REST;
        level.playSound(null, boss.hub().getBlockPos(), SomniumSounds.of("entity.watchmaker.shatter"), boss.getSoundSource(), 2, 1);
        for (var player : boss.targets()) if (WatchmakerRules.sign(player.getX() - center.x, player.getZ() - center.z) != safe && player.getY() - center.y < WatchmakerRules.TOP) boss.strike(level, player, Attack.GLASS);
        return true;
    }

    @Override
    public void stop(Watchmaker boss) { if (boss.hub() != null) boss.hub().light(false); }
}
