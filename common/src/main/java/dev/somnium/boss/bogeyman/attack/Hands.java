package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.ShadowHand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Três mãos saem de baixo da cama e correm pelo chão. A luz as para. */
public final class Hands implements BogeymanAttack {
    private static final int COUNT = 3;
    private static final float SPREAD = 25;

    @Override
    public void warn(Bogeyman boss, int tick) {
        boss.show(Bogeyman.Act.BREATH);
        var bed = boss.bed();
        if (bed == null || !(boss.level() instanceof ServerLevel level)) return;
        AABB under = bed.getBoundingBox();
        level.sendParticles(ParticleTypes.SQUID_INK, true, true, under.getCenter().x, under.minY + 0.1, under.getCenter().z, 6, under.getXsize() / 2, 0, under.getZsize() / 2, 0);
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        var bed = boss.bed();
        var target = boss.target();
        // Trancada no meio do aviso, a cama segura as mãos.
        if (bed != null && !bed.isShut() && target != null && boss.level() instanceof ServerLevel level)
            for (int i = 0; i < COUNT; i++) ShadowHand.reach(level, boss, bed.getBoundingBox(), target.position(), (i - 1) * SPREAD);
        return false;
    }
}
