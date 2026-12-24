package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.GrabbingArm;
import dev.somnium.boss.bogeyman.Hideout;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O Puxão: a colcha estufa do lado do alvo, e um braço sai dali atrás dele. */
public final class Grab implements BogeymanAttack {
    public static final double REACH = 9;

    private @Nullable GrabbingArm arm;

    @Override
    public void warn(Bogeyman boss, int tick) {
        var bed = boss.inside();
        var target = boss.target();
        if (bed == null || target == null) return;
        if (tick % 5 == 0) bed.show(side(bed, target.position())); // o volume corre por baixo atrás dele
        if (tick % 10 == 0 && boss.level() instanceof ServerLevel level) GrabbingArm.dust(level, GrabbingArm.edge(bed.getBoundingBox(), target.position()));
    }

    private static Hideout.Mood side(Hideout bed, Vec3 target) {
        Vec3 to = target.subtract(bed.position());
        Direction front = bed.front();
        double ahead = to.dot(front.getUnitVec3()), right = to.dot(front.getClockWise().getUnitVec3());
        // A cama é mais comprida que larga: compara a distância à beira de cada lado.
        if (ahead - 3.5 >= Math.abs(right) - 2.5) return Hideout.Mood.STIR;
        return right > 0 ? Hideout.Mood.STIR_RIGHT : Hideout.Mood.STIR_LEFT;
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        var bed = boss.inside();
        var target = boss.target();
        if (tick == 0) {
            if (bed == null || target == null || !(boss.level() instanceof ServerLevel level)) return false;
            arm = GrabbingArm.reach(level, boss, bed.getBoundingBox(), target.position());
            bed.show(Hideout.Mood.BURST);
            boss.playSound(Bogeyman.sound("reach"), 2, 1);
        }
        if (arm != null && !arm.isRemoved()) return true;
        if (boss.inside() != null) boss.leave(boss.inside());
        return false;
    }

    @Override
    public void stop(Bogeyman boss) {
        if (arm != null) arm.discard();
        if (boss.inside() != null) boss.inside().show(Hideout.Mood.CALM);
    }
}
