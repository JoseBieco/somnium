package dev.somnium.boss.sandman;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O corpo da Maré. Só se vê: quem fere é o ataque, que a leva de um lado ao outro. */
public class SandWave extends BossProp<Sandman> {
    private static final double SUNK = 0.65, RISE = 3;
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("roll");

    public SandWave(EntityType<? extends SandWave> type, Level level) { super(type, level); }

    public static SandWave raise(ServerLevel level, Sandman boss, Direction way) {
        var wave = new SandWave(SomniumEntities.SAND_WAVE, level);
        wave.boss = boss;
        wave.setYRot(way.toYRot());
        wave.advance(way, -CourtLayout.HALF, 1);
        level.addFreshEntity(wave);
        return wave;
    }

    /** Brota do piso de um lado e afunda do outro. @param front onde está a crista, a partir do meio; @param band o comprimento dela */
    public void advance(Direction way, double front, double band) {
        double sunk = Math.clamp(Math.max((front - CourtLayout.HALF) / band, 1 - (front + CourtLayout.HALF) / RISE), 0, 1);
        Vec3 at = boss.center().relative(way, front);
        setPos(at.x, at.y - SUNK * sunk, at.z);
    }

    @Override
    protected void act(ServerLevel level, Sandman boss) { if (!boss.isFighting()) discard(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<SandWave>("roll", 0, test -> test.setAndContinue(ROLL))); }
}
