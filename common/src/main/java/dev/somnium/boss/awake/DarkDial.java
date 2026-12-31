package dev.somnium.boss.awake;

import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Do Bicho-Papão: o Mostrador se apaga, e só na luz de quatro horas ele se fere. Ele só mergulha: quem espera na luz o traz até ela. */
public final class DarkDial implements Borrowed {
    public static final int HOURS = 12;
    private static final double HOUR_RING = 12, GLOW = 4.5;

    private final int mask;

    public DarkDial(int first) { mask = 0b001001001001 << first; }

    /** As horas acesas, um bit para cada. */
    public int mask() { return mask; }

    public static Vec3 spot(NightmareWeaver boss, int hour) {
        double angle = hour * Math.TAU / HOURS;
        return WeaverArena.above(boss.center(), 0).add(Math.cos(angle) * HOUR_RING, 0, Math.sin(angle) * HOUR_RING);
    }

    @Override
    public Attack only() { return Attack.DIVE; }

    @Override
    public boolean isOpen(NightmareWeaver boss) {
        for (int hour = 0; hour < HOURS; hour++) if ((mask >> hour & 1) == 1 && spot(boss, hour).subtract(boss.position()).horizontalDistance() <= GLOW) return true;
        return false;
    }

    @Override
    public void tick(NightmareWeaver boss, ServerLevel level, int tick) {
        if (tick % 3 != 0) return;
        for (int hour = 0; hour < HOURS; hour++) {
            if ((mask >> hour & 1) == 0) continue;
            Vec3 at = spot(boss, hour);
            level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + 3, at.z, 7, 0.6, 2.2, 0.6, 0);
            for (int i = 0; i < 10; i++) { // a beira da luz
                double angle = (tick * 0.05 + i) * Math.TAU / 10;
                level.sendParticles(ParticleTypes.WAX_ON, true, true, at.x + Math.cos(angle) * GLOW, at.y + 0.1, at.z + Math.sin(angle) * GLOW, 1, 0, 0, 0, 0);
            }
        }
    }
}
