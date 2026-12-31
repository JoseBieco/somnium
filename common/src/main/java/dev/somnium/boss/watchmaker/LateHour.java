package dev.somnium.boss.watchmaker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import dev.somnium.boss.BossProp;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O Eco do próprio Relojoeiro: o corpo que repete o último ataque dele. */
public class LateHour extends BossProp<Watchmaker> {
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(LateHour.class, EntityDataSerializers.INT);

    public LateHour(EntityType<? extends LateHour> type, Level level) { super(type, level); }

    static LateHour of(ServerLevel level, Watchmaker boss, Vec3 at, float yaw) {
        var echo = new LateHour(SomniumEntities.LATE_HOUR, level);
        echo.boss = boss;
        echo.snapTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(echo);
        return echo;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(ACT, Watchmaker.Act.IDLE.ordinal()); }

    void show(Watchmaker.Act act) { entityData.set(ACT, act.ordinal()); }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) { level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 2, getZ(), 3, 0.7, 1.4, 0.7, 0); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<LateHour>("act", 3, test -> test.setAndContinue(Watchmaker.Act.values()[entityData.get(ACT)].animation()))); }
}
