package dev.somnium.boss.watchmaker.attack;

import dev.somnium.boss.watchmaker.BigPincer;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Pinça: desce sobre o último som e prende quem estiver lá. */
public class Pincer implements WatchmakerAttack {
    private static final int LOCK = 12, REST = 18, HOLD_TICKS = 24;
    private static final double RADIUS = 2, HIGH = 11;

    private Vec3 spot = Vec3.ZERO;
    private @Nullable BigPincer pincer;

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        boss.show(Watchmaker.Act.PINCER);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.watchmaker.reach"), 1.5F, 1);
        if (tick <= LOCK) spot = boss.heard();
        boss.turnTo(spot);
        boss.ring(level, ParticleTypes.WAX_ON, spot, RADIUS);
        if (pincer == null) pincer = BigPincer.lower(level, boss, spot.add(0, HIGH, 0));
        double left = 1 - (tick + 1.0) / WatchmakerRules.warning(Attack.PINCER);
        pincer.setPos(spot.x, boss.floor() + HIGH * left, spot.z);
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        if (tick > 0) return tick < REST;
        if (pincer != null) pincer.snap();
        level.playSound(null, spot.x, spot.y, spot.z, SomniumSounds.of("entity.watchmaker.snap"), boss.getSoundSource(), 2, 1);
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(spot);
            if (way.horizontalDistance() > RADIUS || way.y > WatchmakerRules.TOP || !boss.strike(level, player, Attack.PINCER)) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, HOLD_TICKS, 5, false, false, false));
        }
        return true;
    }

    @Override
    public void stop(Watchmaker boss) { if (pincer != null) pincer.discard(); }
}
