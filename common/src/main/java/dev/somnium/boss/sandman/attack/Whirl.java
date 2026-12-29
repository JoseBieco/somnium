package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.Whirlpool;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Redemoinho: um buraco se abre sob o alvo e puxa quem está em volta. */
public class Whirl implements SandmanAttack {
    private static final int AIM = 8, TICKS = 64;

    private Vec3 spot = Vec3.ZERO;

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        if (tick < AIM && boss.target() != null) spot = boss.clamp(boss.target().position());
        else if (spot == Vec3.ZERO) spot = boss.position();
        boss.ring(level, ParticleTypes.WAX_ON, spot, Whirlpool.MOUTH);
        if (tick % 3 == 0) boss.ring(level, ParticleTypes.WHITE_ASH, spot, Whirlpool.RADIUS * (1 - Math.floorMod(tick, 30) / 30.0));
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.WHIRL);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.stir"), 1.5F, 1);
        boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick == 0) {
            Whirlpool.open(level, boss, spot);
            boss.playSound(SomniumSounds.of("entity.sandman.whirl"), 2, 1);
        }
        return tick < TICKS;
    }
}
