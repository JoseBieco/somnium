package dev.somnium.boss.watchmaker;

import dev.somnium.boss.BossProp;
import dev.somnium.entity.TowerPendulum;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O pêndulo do alto da rosácea. A posição é o eixo; o ângulo quem manda é o ataque ou a Volta, e sozinho ele volta ao prumo. */
public class GreatPendulum extends BossProp<Watchmaker> {
    /** Em radianos: até onde ele sobe. */
    public static final double SWING = Math.toRadians(75);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(GreatPendulum.class, EntityDataSerializers.FLOAT);
    private static final double EASE = 0.12;

    private float before, now;
    private boolean held;

    public GreatPendulum(EntityType<? extends GreatPendulum> type, Level level) { super(type, level); }

    static GreatPendulum hang(ServerLevel level, Watchmaker boss) {
        var pendulum = new GreatPendulum(SomniumEntities.GREAT_PENDULUM, level);
        pendulum.boss = boss;
        pendulum.setPos(pendulum.home());
        level.addFreshEntity(pendulum);
        return pendulum;
    }

    private Vec3 home() { return boss.center().add(0, RoseLayout.PIVOT, 0); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(ANGLE, 0F); }

    /** Vale por um tick: quem o segura chama sempre. */
    public void hold(Vec3 pivot, double angle) {
        held = true;
        setPos(pivot);
        entityData.set(ANGLE, (float) angle);
    }

    public double angle() { return entityData.get(ANGLE); }

    /** No cliente, suave entre um tick e outro. */
    public float angle(float partialTick) { return Mth.lerp(partialTick, before, now); }

    /** Para que lado ele vai quando o ângulo cresce. */
    public Vec3 side() {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        return new Vec3(ahead.z, 0, -ahead.x);
    }

    public Vec3 bob() { return position().add(side().scale(Math.sin(angle()) * TowerPendulum.LENGTH)).add(0, -Math.cos(angle()) * TowerPendulum.LENGTH, 0); }

    @Override
    public void tick() {
        super.tick();
        before = now;
        now = entityData.get(ANGLE);
    }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) {
        if (!held) {
            setPos(position().lerp(home(), EASE));
            entityData.set(ANGLE, (float) (angle() * (1 - EASE)));
        }
        held = false;
    }
}
