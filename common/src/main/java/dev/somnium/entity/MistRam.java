package dev.somnium.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Ovelha do Sonho: dá Lã Onírica e, atacada, se desfaz e reaparece adiante. */
public class MistRam extends Animal implements Shearable, GeoEntity {
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Somnium.id("mist_ram_food"));
    private static final ResourceKey<LootTable> SHEARING = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("shearing/mist_ram"));
    private static final EntityDataAccessor<Boolean> SHEARED = SynchedEntityData.defineId(MistRam.class, EntityDataSerializers.BOOLEAN);
    private static final int DISSOLVE_COOLDOWN = 100, DISSOLVE_ATTEMPTS = 16;
    private static final double DISSOLVE_MIN = 4, DISSOLVE_MAX = 8;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private long nextDissolve, dissolvedAt = -1;

    public MistRam(EntityType<? extends MistRam> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.23);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        goalSelector.addGoal(2, new BreedGoal(this, 1));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> stack.is(FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new EatDreamGrassGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) { return stack.is(FOOD); }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return SomniumEntities.MIST_RAM.create(level, EntitySpawnReason.BREEDING);
    }

    /** Fecha os olhos por 4 ticks a cada 4 a 7 segundos. É o que falta ao Insone. */
    public boolean isBlinking() { return (tickCount + getId() * 31) % (80 + getId() % 61) < 4; }

    /** Um terço dos rebanhos que nascem com o mundo traz um Insone no meio. O primeiro do grupo chega sem {@code groupData}. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        boolean herd = groupData == null && reason == EntitySpawnReason.CHUNK_GENERATION && level.getLevel().getGameRules().get(GameRules.SPAWN_MONSTERS);
        if (herd && difficulty.getDifficulty() != Difficulty.PEACEFUL && Math.hypot(getX(), getZ()) >= SomniumEntities.DREAM_SAFE_RADIUS && random.nextInt(3) == 0) {
            SleeplessRam impostor = SomniumEntities.SLEEPLESS_RAM.create(level.getLevel(), reason);
            if (impostor != null) {
                impostor.snapTo(getX(), getY(), getZ(), getYRot(), 0);
                impostor.setPersistenceRequired();
                level.addFreshEntity(impostor);
            }
        }
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    // Lã

    public boolean isSheared() { return entityData.get(SHEARED); }

    @Override
    public boolean readyForShearing() { return isAlive() && !isSheared() && !isBaby(); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.SHEARS)) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level) || !readyForShearing()) return InteractionResult.CONSUME;
        shear(level, SoundSource.PLAYERS, stack);
        gameEvent(GameEvent.SHEAR, player);
        stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, source);
        dropFromShearingLootTable(level, SHEARING, tool, (l, drop) -> spawnAtLocation(l, drop, 1));
        entityData.set(SHEARED, true);
    }

    @Override
    public void ate() {
        super.ate();
        entityData.set(SHEARED, false);
        if (canAgeUp()) ageUp(60);
    }

    /** Morto sem lã, não dá lã. */
    @Override
    protected boolean shouldDropLoot(ServerLevel level) { return !isSheared() && super.shouldDropLoot(level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHEARED, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Sheared", isSheared());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(SHEARED, input.getBooleanOr("Sheared", false));
    }

    // Dissolução

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive() && source.getEntity() != null && level.getGameTime() >= nextDissolve && dissolve(level)) nextDissolve = level.getGameTime() + DISSOLVE_COOLDOWN + 1;
        return hurt;
    }

    private boolean dissolve(ServerLevel level) {
        Vec3 from = position();
        for (int i = 0; i < DISSOLVE_ATTEMPTS; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = DISSOLVE_MIN + random.nextDouble() * (DISSOLVE_MAX - DISSOLVE_MIN);
            BlockPos column = BlockPos.containing(from.x + Math.cos(angle) * distance, from.y, from.z + Math.sin(angle) * distance);
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos feet = column.above(dy);
                Vec3 to = Vec3.atBottomCenterOf(feet);
                double moved = to.distanceTo(from);
                if (moved < DISSOLVE_MIN || moved > DISSOLVE_MAX || !level.isLoaded(feet) || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) continue;
                AABB box = getDimensions(getPose()).makeBoundingBox(to);
                if (!level.noCollision(this, box) || level.containsAnyLiquid(box)) continue;
                mist(level, from);
                stopRiding();
                teleportTo(to.x, to.y, to.z);
                setDeltaMovement(Vec3.ZERO);
                dissolvedAt = level.getGameTime();
                getNavigation().stop();
                mist(level, to);
                level.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.3F, 1.6F);
                triggerAnim("action", "dissolve");
                return true;
            }
        }
        return false;
    }

    /** O empurrão da corrida e o de encantamento chegam depois do dano, com ele já no lugar novo. */
    @Override
    public void knockback(double power, double x, double z, DamageSource source, float damage, boolean fromEffect) {
        if (level().getGameTime() != dissolvedAt) super.knockback(power, x, z, source, damage, fromEffect);
    }

    private void mist(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.7, at.z, 25, 0.4, 0.4, 0.4, 0.03);
    }

    // Som e animação

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.mist_ram.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.mist_ram.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.mist_ram.death"); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.SHEEP_STEP, 0.15F, 1); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<MistRam>("move", 5, test -> test.setAndContinue(test.isMoving() ? WALK : IDLE)),
            new AnimationController<MistRam>("action", 2, test -> PlayState.STOP)
                .triggerableAnim("eat", RawAnimation.begin().thenPlay("eat"))
                .triggerableAnim("dissolve", RawAnimation.begin().thenPlay("dissolve")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
