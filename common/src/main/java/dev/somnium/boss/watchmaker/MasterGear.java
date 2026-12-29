package dev.somnium.boss.watchmaker;

import java.util.Locale;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Uma das três que erguem o pêndulo. Só se quebra enquanto ele sobe, e se refaz para a Volta seguinte. */
public class MasterGear extends BossProp<Watchmaker> {
    /** A ordem vai pela rede. */
    public enum State {
        STILL, TURN, BROKEN;

        private final RawAnimation animation = RawAnimation.begin().thenLoop(name().toLowerCase(Locale.ROOT));
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(MasterGear.class, EntityDataSerializers.INT);
    private static final int SPARKLE = 5;

    private float health;

    public MasterGear(EntityType<? extends MasterGear> type, Level level) { super(type, level); }

    static MasterGear raise(ServerLevel level, Watchmaker boss, Vec3 spot) {
        var gear = new MasterGear(SomniumEntities.MASTER_GEAR, level);
        gear.boss = boss;
        gear.setPos(spot);
        Vec3 way = boss.center().subtract(spot);
        gear.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
        gear.yRotO = gear.getYRot();
        level.addFreshEntity(gear);
        return gear;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(STATE, 0); }

    public State state() { return State.values()[entityData.get(STATE)]; }

    void set(State state) {
        entityData.set(STATE, state.ordinal());
        health = WatchmakerRules.GEAR_HEALTH;
    }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) {
        if (state() == State.TURN && tickCount % SPARKLE == 0) Watchmaker.signal(level, ParticleTypes.WAX_ON, getX(), getY() + 1.4, getZ(), 3, 0.6, 0.7, 0.6, 0);
    }

    @Override
    public boolean isPickable() { return state() == State.TURN; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (state() != State.TURN || boss == null || !(source.getEntity() instanceof ServerPlayer player) || !boss.reaches(player)) return false;
        health -= damage;
        if (health > 0) {
            playSound(SomniumSounds.of("entity.master_gear.hit"), 1.5F, 1);
            return true;
        }
        set(State.BROKEN);
        playSound(SomniumSounds.of("entity.master_gear.break"), 2, 1);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.4, getZ(), 40, 0.6, 0.6, 0.6, 0.4);
        boss.hub().gearBroke(level);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<MasterGear>("state", 3, test -> test.setAndContinue(state().animation))); }
}
