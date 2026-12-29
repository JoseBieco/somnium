package dev.somnium.boss.sandman;

import java.util.HashSet;
import java.util.Set;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Um carneiro de areia que atravessa o pátio aos saltos e se desfaz do outro lado. */
public class SandSheep extends BossProp<Sandman> {
    public static final double SPEED = 0.42;
    private static final double HOP = 1.2;
    private static final int HOP_TICKS = 16;
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("hop");

    private final Set<Entity> struck = new HashSet<>();
    private int phase;

    public SandSheep(EntityType<? extends SandSheep> type, Level level) { super(type, level); }

    /** @param lane a que distância do meio, para o lado; @param phase em que ponto do salto ele começa */
    public static void send(ServerLevel level, Sandman boss, Direction way, double lane, int phase) {
        var sheep = new SandSheep(SomniumEntities.SAND_SHEEP, level);
        sheep.boss = boss;
        sheep.phase = phase;
        Vec3 from = boss.center().relative(way.getOpposite(), CourtLayout.HALF).relative(way.getClockWise(), lane);
        sheep.snapTo(from.x, from.y, from.z, way.toYRot(), 0);
        level.addFreshEntity(sheep);
    }

    @Override
    protected void act(ServerLevel level, Sandman boss) {
        Vec3 next = position().add(Vec3.directionFromRotation(0, getYRot()).scale(SPEED)), out = next.subtract(boss.center());
        if (!boss.isFighting() || Math.max(Math.abs(out.x), Math.abs(out.z)) > CourtLayout.HALF) {
            discard();
            return;
        }
        setPos(next.x, boss.floor() + HOP * Math.abs(Math.sin(Math.PI * (tickCount + phase) / HOP_TICKS)), next.z);
        for (var player : boss.targets()) if (getBoundingBox().intersects(player.getBoundingBox()) && struck.add(player)) boss.strike(level, player, Attack.SHEEP);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<SandSheep>("hop", 0, test -> test.setAndContinue(RUN))); }
}
