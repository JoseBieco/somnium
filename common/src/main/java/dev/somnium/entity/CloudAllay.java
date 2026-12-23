package dev.somnium.entity;

import java.util.Comparator;
import java.util.EnumSet;

import dev.somnium.registry.SomniumSounds;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Responde a sinos com uma corrente de ar. */
public class CloudAllay extends PathfinderMob implements GeoEntity {
    private static final int DRAFT_TICKS = 160, COOLDOWN = 600, GROUND_SEARCH = 8, HOME_RADIUS = 16, VEX_FEAR = 16;
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private long nextDraft;

    public CloudAllay(EntityType<? extends CloudAllay> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.FLYING_SPEED, 0.1).add(Attributes.MOVEMENT_SPEED, 0.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 2));
        goalSelector.addGoal(1, new FleeVexGoal());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        var navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    /** Fica por perto de onde nasceu ou de onde foi solto da guia. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (!hasHome()) setHomeTo(blockPosition(), HOME_RADIUS);
        super.customServerAiStep(level);
    }

    /** Quem foi levado por um jogador não some quando ele se afasta. */
    @Override
    public void whenLeashedTo(Entity holder) {
        super.whenLeashedTo(holder);
        setPersistenceRequired();
    }

    /** Um sino tocou por perto. */
    /** @return se criou a corrente */
    public boolean hearBell(ServerLevel level) {
        if (!isAlive() || level.getGameTime() < nextDraft) return false;
        nextDraft = level.getGameTime() + COOLDOWN;
        Updraft.spawn(level, new Vec3(getX(), draftBase(level), getZ()), DRAFT_TICKS);
        level.playSound(null, blockPosition(), SomniumSounds.of("entity.updraft.start"), SoundSource.NEUTRAL, 1, 1);
        triggerAnim("action", "call");
        return true;
    }

    private double draftBase(ServerLevel level) {
        BlockPos feet = blockPosition();
        for (int i = 0; i <= GROUND_SEARCH; i++) {
            BlockPos pos = feet.below(i);
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(Direction.Axis.Y);
        }
        return getY();
    }

    /** Não esbarra em ninguém: ele paira no meio da coluna e jogaria para fora quem sobe. */
    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void pushEntities() {}

    @Override
    public void travel(Vec3 input) { travelFlying(input, getSpeed()); }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.cloud_allay.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.cloud_allay.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.cloud_allay.death"); }

    @Override
    protected float getSoundVolume() { return 0.4F; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CloudAllay>("move", 5, test -> test.setAndContinue(FLY)),
            new AnimationController<CloudAllay>("action", 2, test -> PlayState.STOP).triggerableAnim("call", RawAnimation.begin().thenPlay("call")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    /** O {@code AvoidEntityGoal} do jogo só acha destino para quem anda no chão. Preso na guia ele não foge, para não a arrebentar. */
    private class FleeVexGoal extends Goal {
        FleeVexGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (isLeashed()) return false;
            var vex = level().getEntitiesOfClass(DistortedVex.class, getBoundingBox().inflate(VEX_FEAR), other -> other.isAlive() && distanceTo(other) < VEX_FEAR)
                .stream().min(Comparator.comparingDouble(CloudAllay.this::distanceToSqr));
            if (vex.isEmpty()) return false;
            Vec3 away = position().subtract(vex.get().position());
            Vec3 pos = AirAndWaterRandomPos.getPos(CloudAllay.this, 10, 4, 0, away.x, away.z, Math.PI / 2);
            return pos != null && vex.get().distanceToSqr(pos) > distanceToSqr(vex.get()) && navigation.moveTo(pos.x, pos.y, pos.z, 2);
        }

        @Override
        public boolean canContinueToUse() { return !navigation.isDone() && !isLeashed(); }
    }
}
