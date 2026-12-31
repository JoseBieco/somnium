package dev.somnium.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O pêndulo da Torre da Alvorada. A posição é o eixo de cima; o ângulo sai da hora do mundo, igual no servidor e em cada cliente. Empurra, sem ferir. */
public class TowerPendulum extends Entity implements GeoEntity {
    /** Do eixo ao meio do peso, e o raio do peso. */
    public static final double LENGTH = 13, BOB = 2;
    private static final int PERIOD = 80;
    private static final double SWING = Math.toRadians(15), THICK = 0.6, PUSH = 0.55, HOP = 0.2, VISIBLE = 128;

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    public TowerPendulum(EntityType<? extends TowerPendulum> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Em radianos; positivo para a esquerda de quem olha para onde a entidade está virada. */
    public static double angle(double time) { return SWING * Math.sin(time % PERIOD / PERIOD * Mth.TWO_PI); }

    /** Para que lado ele vai quando o ângulo cresce. */
    public Vec3 side() {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        return new Vec3(ahead.z, 0, -ahead.x);
    }

    public Vec3 bob(double time) {
        double angle = angle(time);
        return position().add(side().scale(Math.sin(angle) * LENGTH)).add(0, -Math.cos(angle) * LENGTH, 0);
    }

    @Override
    public void tick() {
        long time = level().getGameTime();
        Vec3 side = side(), bob = bob(time);
        double x = Math.abs(side.x) > 0.5 ? BOB : THICK, z = Math.abs(side.x) > 0.5 ? THICK : BOB;
        double way = angle(time + 1) >= angle(time) ? PUSH : -PUSH;
        // Cada um se move no próprio cliente; o servidor só empurra o que é dele.
        for (Entity entity : level().getEntities(this, new AABB(bob.x - x, bob.y - BOB, bob.z - z, bob.x + x, bob.y + BOB, bob.z + z), entity -> !entity.isSpectator() && !entity.noPhysics))
            if (entity.isLocalInstanceAuthoritative()) entity.setDeltaMovement(side.x * way, entity.onGround() ? HOP : Math.min(HOP, entity.getDeltaMovement().y), side.z * way); // no ar, só empurra: erguido a cada tick, ele se feria na queda
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < VISIBLE * VISIBLE; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
