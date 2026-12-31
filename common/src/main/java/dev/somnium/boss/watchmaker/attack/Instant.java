package dev.somnium.boss.watchmaker.attack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerAttack;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Instante: tique, taque, e no terceiro som quem se move leva. Dá meio segundo para parar e perdoa um passo curto. */
public class Instant implements WatchmakerAttack {
    private static final int BEAT = 22, GRACE = 10, WATCH = 16;
    private static final double STEP = 0.7;

    private final Map<ServerPlayer, Vec3> stood = new HashMap<>();
    private final Set<ServerPlayer> struck = new HashSet<>();

    @Override
    public void warn(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) boss.show(Watchmaker.Act.INSTANT);
        if (tick % BEAT == 0 && tick / BEAT < 2) level.playSound(null, boss.hub().getBlockPos(), SomniumSounds.of(tick == 0 ? "entity.watchmaker.tick" : "entity.watchmaker.tock"), boss.getSoundSource(), 3, 1);
    }

    @Override
    public boolean run(Watchmaker boss, ServerLevel level, int tick) {
        if (tick == 0) {
            level.playSound(null, boss.hub().getBlockPos(), SomniumSounds.of("entity.watchmaker.freeze"), boss.getSoundSource(), 3, 1);
            for (var player : boss.targets()) Watchmaker.signal(level, ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 12, 0.5, 0.8, 0.5, 0);
        }
        if (tick < GRACE) return true;
        for (var player : boss.targets()) {
            Vec3 at = stood.computeIfAbsent(player, who -> who.position());
            if (player.position().subtract(at).horizontalDistance() <= STEP || !struck.add(player)) continue;
            boss.strike(level, player, Attack.INSTANT);
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.6, 0.3, 0.2);
        }
        return tick < GRACE + WATCH;
    }
}
