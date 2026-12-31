package dev.somnium.boss.mirror.attack;

import dev.somnium.boss.mirror.DoubleAttack;
import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.MirrorLayout;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Troca: a moldura toda brilha, e os dois mudam de lado. */
public class Swap implements DoubleAttack {
    @Override
    public void warn(TheDouble boss, ServerLevel level, int tick) {
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.the_double.swap_warning"), 2, 1);
        MirrorLayout layout = boss.layout();
        double reach = (double) MirrorLayout.HALF * tick / DoubleRules.warning(Attack.SWAP);
        boss.line(level, ParticleTypes.WITCH, layout.at(-reach, 0), layout.at(reach, 0));
        if (boss.reflected() != null) for (Vec3 at : new Vec3[] {boss.position(), boss.reflected().position()}) TheDouble.signal(level, ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.1, at.z, 4, 0.4, 0.05, 0.4, 0.02);
    }

    @Override
    public boolean run(TheDouble boss, ServerLevel level, int tick) {
        boss.lead(level);
        return false;
    }
}
