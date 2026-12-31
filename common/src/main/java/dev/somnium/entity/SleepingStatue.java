package dev.somnium.entity;

import java.util.Locale;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Um dos cinco, pequeno e de pedra, dormindo na Clareira. Só existe para quem venceu o Tecelão de olhos abertos. */
public class SleepingStatue extends Entity implements GeoEntity {
    public enum Who { BOGEYMAN, WAKER, SANDMAN, WATCHMAKER, DOUBLE }

    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(SleepingStatue.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    public SleepingStatue(EntityType<? extends SleepingStatue> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static void place(ServerLevel level, Who who, Vec3 spot, float yRot) {
        var statue = new SleepingStatue(SomniumEntities.SLEEPING_STATUE, level);
        statue.entityData.set(WHO, who.ordinal());
        statue.snapTo(spot.x, spot.y, spot.z, yRot, 0);
        level.addFreshEntity(statue);
    }

    public Who who() { return Who.values()[Math.clamp(entityData.get(WHO), 0, Who.values().length - 1)]; }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) { return SomniumSavedData.get(player.level().getServer()).hasBeatenAwakened(player.getUUID()); }

    @Override
    public void tick() {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(WHO, 0); }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        String name = input.getStringOr("who", "");
        for (Who who : Who.values()) if (who.name().toLowerCase(Locale.ROOT).equals(name)) entityData.set(WHO, who.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) { output.putString("who", who().name().toLowerCase(Locale.ROOT)); }

    /** De pedra: uma pose só, parada. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<SleepingStatue>("pose", 0, test -> test.setAndContinue(RawAnimation.begin().thenLoop(who().name().toLowerCase(Locale.ROOT))))); }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
