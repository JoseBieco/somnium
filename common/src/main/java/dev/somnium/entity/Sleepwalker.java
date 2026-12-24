package dev.somnium.entity;

import java.util.EnumSet;
import java.util.function.BiConsumer;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Dorme andando. Acorda com barulho e vai até onde ouviu: não sabe onde o jogador está, só onde ele fez barulho. */
public class Sleepwalker extends TruceMob {
    private static final int AWAKE_TICKS = 200, HIT_INTERVAL = 20;
    /** Subida por tick acima da qual é um pulo, e não um degrau. */
    private static final double JUMP = 0.2;
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(Sleepwalker.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SLEEPWALK = RawAnimation.begin().thenLoop("sleepwalk"), STAND = RawAnimation.begin().thenLoop("stand"),
        RUN = RawAnimation.begin().thenLoop("run"), SEARCH = RawAnimation.begin().thenLoop("search");

    private final DynamicGameEventListener<Ear> ear = new DynamicGameEventListener<>(new Ear());
    private Vec3 noise = Vec3.ZERO;
    private int awakeFor, nextHit;

    public Sleepwalker(EntityType<? extends Sleepwalker> type, Level level) {
        super(type, level, Truce.DREAM);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    /** No escuro, como os outros, mas nunca perto da chegada. */
    public static boolean canSpawn(EntityType<Sleepwalker> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return Math.hypot(pos.getX(), pos.getZ()) >= SomniumEntities.DREAM_SAFE_RADIUS && checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new InvestigateGoal());
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.4));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(AWAKE, false);
    }

    public boolean isAwake() { return entityData.get(AWAKE); }

    /** Acorda, ou continua acordado, e vai até lá. */
    public void hear(Vec3 where) {
        noise = where;
        awakeFor = AWAKE_TICKS;
        if (isAwake()) return;
        entityData.set(AWAKE, true);
        playSound(SomniumSounds.of("entity.sleepwalker.wake"), 1.2F, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (nextHit > 0) nextHit--;
        if (awakeFor > 0 && --awakeFor == 0) entityData.set(AWAKE, false);
        for (Player player : level.players()) {
            Vec3 step = player.getKnownMovement();
            double radius = NoiseRules.radius(player.isShiftKeyDown(), step.lengthSqr() > 1.0E-4, player.isSprinting() && step.lengthSqr() > 1.0E-4 || step.y > JUMP && !player.onGround());
            if (radius > 0 && distanceToSqr(player) <= radius * radius && isPrey(player)) hear(player.position());
        }
        if (!isAwake() || nextHit > 0) return;
        for (Player player : level.players()) if (isPrey(player) && isWithinMeleeAttackRange(player) && hasLineOfSight(player)) {
            nextHit = HIT_INTERVAL;
            lookAt(player, 180, 90);
            triggerAnim("action", "attack");
            doHurtTarget(level, player);
            return;
        }
    }

    @Override
    protected void provoked(ServerPlayer player) { hear(player.position()); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        Entity attacker = source.getEntity();
        if (hurt && attacker != null && isAlive()) hear(attacker.position());
        return hurt;
    }

    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
        if (level() instanceof ServerLevel level) action.accept(ear, level);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() { return isAwake() ? null : SomniumSounds.of("entity.sleepwalker.ambient"); }

    @Override
    public int getAmbientSoundInterval() { return 160; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.sleepwalker.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.sleepwalker.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<Sleepwalker>movement(mob -> {
            boolean moving = mob.walkAnimation.speed() > 0.05F;
            return mob.isAwake() ? moving ? RUN : SEARCH : moving ? SLEEPWALK : STAND;
        }), new AnimationController<Sleepwalker>("action", 2, test -> PlayState.STOP).triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }

    /** Ouve bloco quebrado e colocado por jogador. Agachar não abafa isso. */
    private class Ear implements GameEventListener {
        private final PositionSource source = new EntityPositionSource(Sleepwalker.this, getEyeHeight());

        @Override
        public PositionSource getListenerSource() { return source; }

        @Override
        public int getListenerRadius() { return (int) NoiseRules.LOUD; }

        @Override
        public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 where) {
            if (!event.is(GameEvent.BLOCK_PLACE) && !event.is(GameEvent.BLOCK_DESTROY) || !(context.sourceEntity() instanceof Player player) || !isPrey(player)) return false;
            hear(where);
            return true;
        }
    }

    private class InvestigateGoal extends Goal {
        InvestigateGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() { return isAwake(); }

        @Override
        public void tick() {
            if (distanceToSqr(noise) > 1) getNavigation().moveTo(noise.x, noise.y, noise.z, 1);
            getLookControl().setLookAt(noise.x, noise.y + 1.5, noise.z);
        }

        @Override
        public void stop() { getNavigation().stop(); }
    }
}
