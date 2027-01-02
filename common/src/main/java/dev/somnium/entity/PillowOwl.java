package dev.somnium.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BiConsumer;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.parrot.ShoulderRidingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Coruja-Travesseiro: dorme nos galhos do Bosque e, amiga, vigia do ombro. O que ela faz no ombro está em {@link OwlWatch}. */
public class PillowOwl extends ShoulderRidingEntity implements GeoEntity {
    public static final int FEATHER_MIN = 6000, FEATHER_MAX = 12_000, AWAKE_TICKS = 160;
    public static final double HEARING = 8;
    private static final int PERCH_ATTEMPTS = 5, PERCH_REACH = 10, HEAL = 4;
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(PillowOwl.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep"), IDLE = RawAnimation.begin().thenLoop("idle"), FLY = RawAnimation.begin().thenLoop("fly");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final DynamicGameEventListener<NoiseEar> ear = new DynamicGameEventListener<>(new NoiseEar(this, HEARING, player -> !isOwnedBy(player), this::startle));
    private int awakeFor, featherTime;
    private boolean restless;

    public PillowOwl(EntityType<? extends PillowOwl> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 10, false);
        featherTime = nextFeather();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** Só sobre copa ou galho onírico. */
    public static boolean canSpawn(EntityType<PillowOwl> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) { return isPerch(level.getBlockState(pos.below())); }

    private static boolean isPerch(BlockState state) { return state.is(SomniumBlocks.DREAM_LEAVES) || state.is(SomniumBlocks.DREAM_LOG); }

    private int nextFeather() { return FEATHER_MIN + random.nextInt(FEATHER_MAX - FEATHER_MIN); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new PanicGoal(this, 1.25));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new FollowOwnerGoal(this, 1, 5, 1));
        goalSelector.addGoal(2, new SettleGoal());
        goalSelector.addGoal(3, new ChangePerchGoal());
    }

    @Override
    protected PathNavigation createNavigation(Level level) { return new FlyingPathNavigation(this, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASLEEP, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("FeatherTime", featherTime);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        featherTime = input.getIntOr("FeatherTime", nextFeather());
    }

    public boolean isAsleep() { return entityData.get(ASLEEP); }

    /** Acorda e procura outro galho. A que foi posta num poleiro só abre os olhos. */
    public void startle(Vec3 noise) {
        if (isAsleep()) playSound(SomniumSounds.of("entity.pillow_owl.ambient"), 0.8F, 1.2F);
        awakeFor = AWAKE_TICKS;
        entityData.set(ASLEEP, false);
        restless = !isTame();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (awakeFor > 0) awakeFor--;
        for (Player player : level.players()) {
            double radius = Math.min(HEARING, NoiseRules.radius(player));
            if (radius > 0 && !isOwnedBy(player) && !player.isSpectator() && distanceToSqr(player) <= radius * radius) startle(player.position());
        }
        entityData.set(ASLEEP, awakeFor == 0 && onGround() && !restless && (isTame() ? isOrderedToSit() : isPerch(level.getBlockState(getOnPos()))));
        if (--featherTime > 0) return;
        featherTime = nextFeather();
        spawnAtLocation(level, SomniumItems.SLUMBER_FEATHER);
        playSound(SomniumSounds.of("entity.pillow_owl.flap"), 0.6F, 1.3F);
    }

    /** Desce devagar, batendo as asas. */
    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0) setDeltaMovement(motion.multiply(1, 0.6, 1));
        if (!onGround() && !level().isClientSide() && tickCount % 8 == 0) playSound(SomniumSounds.of("entity.pillow_owl.flap"), 0.25F, 1);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLOW_BERRIES) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!(level() instanceof ServerLevel)) return InteractionResult.SUCCESS;
            stack.consume(1, player);
            if (isTame()) heal(HEAL);
            else {
                tame(player);
                setOrderedToSit(false);
                restless = false;
                level().broadcastEntityEvent(this, (byte) 7); // corações
            }
            playSound(SomniumSounds.of("entity.pillow_owl.ambient"), 1, 1.1F);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (hand != InteractionHand.MAIN_HAND || !isTame() || !isOwnedBy(player)) return super.mobInteract(player, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        setOrderedToSit(!isOrderedToSit());
        jumping = false;
        navigation.stop();
        player.sendOverlayMessage(Component.translatable(isOrderedToSit() ? "somnium_insomnia_plane.pillow_owl.stays" : "somnium_insomnia_plane.pillow_owl.follows"));
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean isFood(ItemStack stack) { return false; }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) { return null; }

    @Override
    protected boolean canFlyToOwner() { return true; }

    /** Sem dono, some longe do jogador como as outras criaturas do ambiente; com dono, nem some nem ocupa lugar no limite delas. */
    @Override
    public boolean removeWhenFarAway(double distance) { return !isTame() && !hasCustomName(); }

    @Override
    public boolean requiresCustomPersistence() { return isTame() || super.requiresCustomPersistence(); }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isPushable() { return !isOrderedToSit(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            setOrderedToSit(false);
            startle(position());
        }
        return hurt;
    }

    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
        if (level() instanceof ServerLevel level) action.accept(ear, level);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() { return isAsleep() ? SomniumSounds.of("entity.pillow_owl.snore") : SomniumSounds.of("entity.pillow_owl.ambient"); }

    @Override
    public int getAmbientSoundInterval() { return 240; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.pillow_owl.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.pillow_owl.death"); }

    @Override
    protected float getSoundVolume() { return 0.5F; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PillowOwl>("move", 4, test -> test.setAndContinue(isAsleep() ? SLEEP : onGround() ? IDLE : FLY)),
            new AnimationController<PillowOwl>("action", 1, test -> PlayState.STOP).triggerableAnim("hoot", RawAnimation.begin().thenPlay("hoot")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    /** Voa até o ombro do dono. O objetivo do papagaio só o pousa quando os dois se esbarram. */
    private class SettleGoal extends Goal {
        private static final double SIGHT = 16, TOUCH = 1.6;
        private static final int REPLAN = 5;

        SettleGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            return getOwner() instanceof ServerPlayer owner && owner.level() == level() && !isOrderedToSit() && !isLeashed() && canSitOnShoulder() && !owner.isSpectator() && !owner.isInWater() && !owner.isSleeping() && !owner.isPassenger()
                && ((OwlPerch) owner).somnium$owls() != (OwlPerch.LEFT | OwlPerch.RIGHT) && distanceTo(owner) < SIGHT;
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            // Entre uma conferência e outra o dono pode ter saído do jogo.
            if (!(getOwner() instanceof ServerPlayer owner) || owner.level() != level()) return;
            if (distanceTo(owner) < TOUCH) setEntityOnShoulder(owner);
            else if (tickCount % REPLAN == 0) getNavigation().moveTo(owner, 1.2);
        }
    }

    /** Voa até outro galho e volta a dormir. */
    private class ChangePerchGoal extends Goal {
        ChangePerchGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (isTame() || isAsleep()) return false;
            boolean lost = onGround() && !isPerch(level().getBlockState(getOnPos()));
            return (restless || lost && random.nextInt(20) == 0) && getNavigation().isDone();
        }

        @Override
        public void start() {
            List<BlockPos> perches = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-PERCH_REACH, -PERCH_REACH / 2, -PERCH_REACH), blockPosition().offset(PERCH_REACH, PERCH_REACH / 2, PERCH_REACH)))
                if (pos.distManhattan(blockPosition()) > 3 && level().isLoaded(pos) && level().getBlockState(pos).isAir() && isPerch(level().getBlockState(pos.below()))) perches.add(pos.immutable());
            for (int i = 0; i < PERCH_ATTEMPTS && !perches.isEmpty(); i++) {
                BlockPos pos = perches.remove(random.nextInt(perches.size()));
                // Exato: a um bloco do galho ela pararia no ar, ao lado da copa, e cairia.
                Path path = getNavigation().createPath(pos, 0);
                if (path != null && path.canReach() && getNavigation().moveTo(path, 1)) break;
            }
            restless = false;
        }

        @Override
        public boolean canContinueToUse() { return !getNavigation().isDone(); }
    }
}
