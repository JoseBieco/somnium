package dev.somnium.boss.attack;

import dev.somnium.boss.InsomniaNeedle;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAttack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Cinco agulhas em leque. A mira é a do fim do aviso. */
public final class Needles implements WeaverAttack {
    private @Nullable ServerPlayer target;

    @Override
    public void warn(NightmareWeaver boss, int tick) {
        if (tick == 0) target = boss.pickTarget();
        boss.show(NightmareWeaver.Act.SPREAD);
        if (target != null) boss.face(target.position());
        if (boss.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.WITCH, true, true, boss.getX(), boss.getY(0.6), boss.getZ(), 6, 2.5, 0.3, 2.5, 0);
    }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        if (target == null || !target.isAlive() || target.level() != boss.level()) target = boss.pickTarget();
        // As cópias atiram junto, sem ferir.
        if (target != null) for (NightmareWeaver each : boss.all()) InsomniaNeedle.fan(each, target.getBoundingBox().getCenter(), each.isHarmless());
        return false;
    }
}
