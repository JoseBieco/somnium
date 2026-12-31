package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.CourtLayout;
import dev.somnium.boss.sandman.SandSheep;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Carneirinhos: cinco lado a lado atravessam o pátio aos saltos, duas vezes e do mesmo lado: a segunda leva parte antes de a primeira chegar. Passa-se entre eles. */
public class Sheep implements SandmanAttack {
    private static final int COUNT = 5, SECOND = 45, LEAD = 25, TICKS = 100;
    private static final double GAP = 4;

    private Direction way = Direction.NORTH;
    private double middle;

    private void aim(Sandman boss) {
        if (boss.target() == null) return;
        Vec3 out = boss.target().position().subtract(boss.center());
        Direction side = way.getClockWise();
        double most = CourtLayout.HALF - 1 - GAP * (COUNT / 2);
        middle = Math.clamp(out.x * side.getStepX() + out.z * side.getStepZ(), -most, most);
    }

    private double lane(int index) { return middle + (index - COUNT / 2) * GAP; }

    private void lanes(Sandman boss, ServerLevel level, int tick) {
        double along = -CourtLayout.HALF + Math.floorMod(tick, 10) * 0.4;
        for (int i = 0; i < COUNT; i++) for (double far = along; far < CourtLayout.HALF; far += 4) {
            Vec3 at = boss.center().relative(way, far).relative(way.getClockWise(), lane(i));
            boss.mark(level, ParticleTypes.WAX_ON, at.x, at.z, 1, 0.1);
        }
    }

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        if (tick == -dev.somnium.boss.sandman.SandmanRules.EARLY) {
            way = Direction.Plane.HORIZONTAL.getRandomDirection(boss.getRandom());
            aim(boss);
        }
        lanes(boss, level, tick);
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.SHEEP);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.count"), 1.5F, 1);
        boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick == SECOND - LEAD) aim(boss);
        if (tick >= SECOND - LEAD && tick < SECOND) lanes(boss, level, tick);
        if (tick == 0 || tick == SECOND) {
            for (int i = 0; i < COUNT; i++) SandSheep.send(level, boss, way, lane(i), i % 2 * 8);
            boss.playSound(SomniumSounds.of("entity.sand_sheep.bleat"), 2, 1);
        }
        return tick < TICKS;
    }
}
