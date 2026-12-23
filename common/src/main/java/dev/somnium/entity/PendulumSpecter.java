package dev.somnium.entity;

import dev.somnium.registry.SomniumSounds;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Não ataca corpo a corpo: fere com o pulso, a cada troca de ritmo da aura. */
public class PendulumSpecter extends NightmareMonster {
    public static final double AURA = 6;
    public static final int PHASE_TICKS = 80, WARNING_TICKS = 20;
    private static final float PULSE_DAMAGE = 6;
    private static final int RING_PARTICLES = 14, PULSE_PARTICLES = 90;
    private static final int FAST_COLOR = 0xF2B84B, SLOW_COLOR = 0x5C8BE0, WARNING_COLOR = 0xFFF4F0;
    private static final TimeZone FAST_ZONE = new TimeZone(AURA, 1.3, 1.3, entity -> !(entity instanceof PendulumSpecter)), SLOW_ZONE = new TimeZone(AURA, 0.6, 0.4, FAST_ZONE.affects());
    private static final EntityDataAccessor<Boolean> FAST = SynchedEntityData.defineId(PendulumSpecter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WARNING = SynchedEntityData.defineId(PendulumSpecter.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SWING = RawAnimation.begin().thenLoop("swing"), SWING_FAST = RawAnimation.begin().thenLoop("swing_fast");

    private int phaseTicks;

    public PendulumSpecter(EntityType<? extends PendulumSpecter> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 45).add(Attributes.ATTACK_DAMAGE, PULSE_DAMAGE).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {} // só persegue
        });
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FAST, false);
        data.define(WARNING, false);
    }

    public boolean isFast() { return entityData.get(FAST); }

    /** Verdadeiro nos {@value #WARNING_TICKS} ticks antes da troca. */
    public boolean isWarning() { return entityData.get(WARNING); }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        if (!(level() instanceof ServerLevel level)) {
            ring(RING_PARTICLES);
            return;
        }
        if (++phaseTicks == PHASE_TICKS) {
            phaseTicks = 0;
            entityData.set(FAST, !isFast());
            pulse(level);
        }
        entityData.set(WARNING, phaseTicks >= PHASE_TICKS - WARNING_TICKS);
        TimeZones.apply(level, position(), isFast() ? FAST_ZONE : SLOW_ZONE);
    }

    /** Poupa os outros monstros, senão o Pesadelo se limparia sozinho. */
    private void pulse(ServerLevel level) {
        playSound(SomniumSounds.of("entity.pendulum_specter.pulse"), 1, isFast() ? 1.3F : 0.9F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), AURA * 2, AURA * 2, AURA * 2).inflate(1), e -> !(e instanceof Enemy) && e.distanceToSqr(this) <= AURA * AURA))
            victim.hurtServer(level, damageSources().indirectMagic(this, this), PULSE_DAMAGE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (FAST.equals(data) && level().isClientSide() && tickCount > 0) ring(PULSE_PARTICLES);
    }

    private void ring(int particles) {
        var dust = new DustParticleOptions(isWarning() ? WARNING_COLOR : isFast() ? FAST_COLOR : SLOW_COLOR, 1.2F);
        for (int i = 0; i < particles; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            level().addParticle(dust, true, true, getX() + Math.cos(angle) * AURA, getY() + 0.1, getZ() + Math.sin(angle) * AURA, 0, 0, 0);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.pendulum_specter.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.pendulum_specter.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.pendulum_specter.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<PendulumSpecter>movement(specter -> specter.isFast() ? SWING_FAST : SWING));
    }
}
