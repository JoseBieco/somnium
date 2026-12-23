package dev.somnium.boss.attack;

import java.util.List;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAttack;
import dev.somnium.entity.DistortedVex;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

/** Completa dois Vexes a serviço dele, nunca mais que isso. */
public final class Call implements WeaverAttack {
    private static final int MOST = 2;

    @Override
    public void warn(NightmareWeaver boss, int tick) {
        boss.show(NightmareWeaver.Act.SCREAM);
        if (boss.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.SCULK_SOUL, true, true, boss.getX(), boss.getY(), boss.getZ(), 2, 1.5, 0.3, 1.5, 0.02);
    }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        if (!(boss.level() instanceof ServerLevel level)) return false;
        for (int i = servants(level, boss).size(); i < MOST; i++) {
            DistortedVex vex = SomniumEntities.DISTORTED_VEX.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (vex == null) break;
            vex.snapTo(boss.getX() + (i == 0 ? 2 : -2), boss.getY(), boss.getZ(), boss.getYRot(), 0);
            vex.finalizeSpawn(level, level.getCurrentDifficultyAt(vex.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
            vex.serve(boss);
            level.addFreshEntity(vex);
        }
        return false;
    }

    public static List<DistortedVex> servants(ServerLevel level, NightmareWeaver boss) { return level.getEntitiesOfClass(DistortedVex.class, new AABB(boss.center()).inflate(64), vex -> vex.isAlive() && vex.serves(boss)); }
}
