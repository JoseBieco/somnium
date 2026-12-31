package dev.somnium.entity;

import java.util.Locale;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.mojang.serialization.Codec;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Congela enquanto alguém a olha. */
public class ParalysisSentinel extends NightmareMonster {
    /** No Círculo de Estátuas: {@code WAITING} é a verdadeira, parada como as outras até ter alguém às costas; {@code STATUE} é pedra, para sempre. */
    public enum Guise implements StringRepresentable {
        NONE, WAITING, STATUE;

        private static final Codec<Guise> CODEC = StringRepresentable.fromEnum(Guise::values);

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final double WAKE_RADIUS = 5;
    public static final TagKey<Item> WAKEFULNESS_WEAPONS = TagKey.create(Registries.ITEM, Somnium.id("wakefulness_weapons"));
    private static final int STRIDE = 3, GRACE = 3, RECOVERY_TICKS = 30, STEP_INTERVAL = 10;
    private static final float FROZEN_DAMAGE = 0.25F, STEP_VOLUME = 1.5F; // 24 blocos
    private static final EntityDataAccessor<Boolean> FROZEN = SynchedEntityData.defineId(ParalysisSentinel.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DISGUISED = SynchedEntityData.defineId(ParalysisSentinel.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), STILL = RawAnimation.begin().thenLoop("still"), RUN = RawAnimation.begin().thenLoop("run");
    /** Correndo, o rosto aparece. Vista ou parada, ela é uma estátua com as mãos nos olhos. */
    private RawAnimation pose = IDLE;

    private Guise guise = Guise.NONE;
    private int unseen = GRACE + 1;
    /** O último a olhar para ela, até ela o escolher como alvo. */
    private @Nullable Player watcher;
    private int recovering;
    /** Onde estava no tick anterior. No cliente o jogo a desloca fora do {@code super.tick()}, e medir só em volta dele daria sempre zero. */
    private Vec3 lastPosition = Vec3.ZERO;
    /** Ticks desde o último passo de verdade. O contador de passos do jogo leva mais de um segundo para zerar, e ela correria parada. */
    private int stopped = STRIDE + 1;

    public ParalysisSentinel(EntityType<? extends ParalysisSentinel> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.MOVEMENT_SPEED, 0.42).add(Attributes.FOLLOW_RANGE, GazeRules.RANGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Sem o sorteio do jogo: as brechas em que ninguém a olha são curtas demais para demorar a notar alguém.
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 0, true, false, null) {
            /** Quem a viu vira a presa, mesmo com um galho ou a Névoa tapando os olhos dela. */
            @Override
            protected void findTarget() {
                super.findTarget();
                if (target == null && watcher != null && watcher.level() == level() && mob.canAttack(watcher)) target = watcher;
                watcher = null;
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FROZEN, false);
        data.define(DISGUISED, false);
    }

    public Guise guise() { return guise; }

    /** Como {@link #guise}, mas também no cliente, para a Lente. */
    public boolean isDisguised() { return entityData.get(DISGUISED); }

    public void setGuise(Guise guise) {
        this.guise = guise;
        entityData.set(FROZEN, guise != Guise.NONE);
        entityData.set(DISGUISED, guise != Guise.NONE);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (guise != Guise.NONE) output.store("Guise", Guise.CODEC, guise);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setGuise(input.read("Guise", Guise.CODEC).orElse(Guise.NONE));
    }

    /** Vista por alguém agora, disfarçada ou vista nos últimos {@value #GRACE} ticks. */
    public boolean isFrozen() { return entityData.get(FROZEN); }

    /** Parada e vulnerável depois de atacar. */
    public boolean isRecovering() { return recovering > 0; }

    /** Se a pose dela agora é a de corrida. */
    public boolean isRunning() { return pose == RUN; }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level) {
            if (recovering > 0) recovering--;
            Player seenBy = watcher(level);
            if (seenBy != null) watcher = seenBy;
            unseen = seenBy != null ? 0 : Math.min(unseen + 1, GRACE + 1);
            boolean released = isFrozen() && unseen > GRACE;
            if (guise == Guise.WAITING && unseen > GRACE) wake(level.getNearestPlayer(getX(), getY(), getZ(), WAKE_RADIUS, player -> player instanceof Player prey && !prey.isCreative() && canAttack(prey)));
            entityData.set(FROZEN, guise != Guise.NONE || unseen <= GRACE);
            // O jogo conta o tempo congelada como tempo presa no caminho, e desistiria dele.
            if (released) getNavigation().recomputePath();
            if (isImmobile()) setDeltaMovement(0, guise == Guise.NONE ? getDeltaMovement().y : Math.min(getDeltaMovement().y, 0), 0);
        }
        super.tick();
        // Aqui e não no controlador, que só roda com ela na tela: a perseguição é sempre pelas costas.
        boolean moved = position().subtract(lastPosition).horizontalDistanceSqr() > 1.0E-3;
        lastPosition = position();
        stopped = moved ? 0 : Math.min(stopped + 1, STRIDE + 1);
        pose = isFrozen() ? STILL : stopped <= STRIDE ? RUN : IDLE;
        if (!level().isClientSide() && tickCount % STEP_INTERVAL == 0 && onGround() && moved)
            playSound(SomniumEntities.SENTINEL_STEP, STEP_VOLUME, 0.9F + random.nextFloat() * 0.2F);
    }

    private void wake(@Nullable Player prey) {
        if (prey == null) return;
        setGuise(Guise.NONE);
        setTarget(prey);
    }

    private @Nullable Player watcher(ServerLevel level) {
        Vec3[] points = {position().add(0, 0.1, 0), getBoundingBox().getCenter(), getEyePosition()};
        for (Player player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !player.isAlive()) continue;
            Vec3 eye = player.getEyePosition(), look = player.getViewVector(1);
            for (Vec3 point : points)
                if (GazeRules.isSeen(eye, look, point) && level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return player;
        }
        return null;
    }

    @Override
    protected boolean isImmobile() { return super.isImmobile() || isFrozen() || isRecovering(); }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        recovering = RECOVERY_TICKS;
        triggerAnim("action", "attack");
        return super.doHurtTarget(level, target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (guise == Guise.WAITING) setGuise(Guise.NONE);
        var weapon = source.getWeaponItem();
        boolean reduced = isFrozen() && !isRecovering() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (weapon == null || !weapon.is(WAKEFULNESS_WEAPONS));
        return super.hurtServer(level, source, reduced ? dev.somnium.boss.watchmaker.Echo.once(source, damage, damage * FROZEN_DAMAGE) : damage);
    }

    // Estátua: nada a fere, move ou apaga.

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return guise == Guise.STATUE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) { return guise != Guise.STATUE && super.addEffect(effect, source); }

    @Override
    public boolean isPushable() { return guise == Guise.NONE && super.isPushable(); }

    @Override
    public boolean isPushedByFluid() { return guise == Guise.NONE && super.isPushedByFluid(); }

    @Override
    public PushReaction getPistonPushReaction() { return guise == Guise.NONE ? super.getPistonPushReaction() : PushReaction.IGNORE_ENTITY; }

    @Override
    public boolean canBeLeashed() { return guise == Guise.NONE && super.canBeLeashed(); }

    @Override
    protected boolean canRide(Entity vehicle) { return guise == Guise.NONE && super.canRide(vehicle); }

    /** O tipo não é marcado como hostil para o Pacífico: o jogo nem recarregaria as estátuas. */
    @Override
    public void checkDespawn() {
        if (guise == Guise.STATUE) return;
        if (level().getDifficulty() == Difficulty.PEACEFUL) discard();
        else super.checkDespawn();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected @Nullable SoundEvent getAmbientSound() { return guise != Guise.NONE ? null : SomniumSounds.of("entity.paralysis_sentinel.ambient"); }

    @Override
    public int getAmbientSoundInterval() { return 400; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.paralysis_sentinel.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.paralysis_sentinel.death"); }

    /** Vista, ela já está na pose de estátua: nenhum gesto acontece diante de quem olha. */
    @Override
    protected int transitionTicks() { return isFrozen() && isAlive() ? 0 : super.transitionTicks(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<ParalysisSentinel>movement(sentinel -> sentinel.pose),
            new AnimationController<ParalysisSentinel>("action", 2, test -> PlayState.STOP).triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }
}
