package dev.somnium.entity;

import net.minecraft.util.Mth;
import dev.somnium.registry.SomniumTriggers;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.server.level.ServerPlayer;
import dev.somnium.registry.SomniumBlocks;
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

/** Ovelha do Sonho: dá Lã Onírica e, atacada, se desfaz e reaparece adiante. Com dono e sela, é a montaria do Plano. */
public class MistRam extends Animal implements Shearable, OwnableEntity, PlayerRideableJumping, Saddleable, GeoEntity {
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Somnium.id("mist_ram_food"));
    private static final ResourceKey<LootTable> SHEARING = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("shearing/mist_ram"));
    private static final EntityDataAccessor<Boolean> SHEARED = SynchedEntityData.defineId(MistRam.class, EntityDataSerializers.BOOLEAN);
    private static final int DISSOLVE_COOLDOWN = 100, DISSOLVE_ATTEMPTS = 16;
    private static final double DISSOLVE_MIN = 4, DISSOLVE_MAX = 8;
    /** Só na dimensão das ilhas: abaixo disto não há mais chão. */
    public static final double LOWEST = 60;
    public static final int TAMED_HEALTH = 20, TRUST_ODDS = 3, RETURN_COOLDOWN = 1200, GLIDE_TICKS = 60;
    private static final int FIRM_EVERY = 5, WIDEST = 24, LEAP = 12, LEAP_DEPTH = 8;
    private static final float RIDDEN_SPEED = 0.165F, FULL_CHARGE = 80, BACKWARDS = 0.25F, SIDEWAYS = 0.5F;
    private static final double JUMP_SPEED = 0.62, GLIDE_FALL = 0.08, AIR_SPEED = 0.38, AIR_TURN = 0.5, CALL_NEAR = 6, CALL_REACH = 4, RIDER_ROOM = 1.2;
    private static final EntityDataAccessor<Boolean> TRUSTING = SynchedEntityData.defineId(MistRam.class, EntityDataSerializers.BOOLEAN), GLIDING = SynchedEntityData.defineId(MistRam.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
        GALLOP = RawAnimation.begin().thenLoop("gallop"), GLIDE = RawAnimation.begin().thenLoop("glide");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private long nextDissolve, dissolvedAt = -1, nextReturn;
    private @Nullable EntityReference<LivingEntity> owner;
    /** Onde os dois estiveram em chão firme pela última vez. */
    private @Nullable Vec3 firm;
    private boolean staying;
    private float jumpScale;
    private int glided;
    /** De onde o cavaleiro saiu do chão, ou onde está nele. */
    private @Nullable Vec3 takeoff;
    private boolean leaping;

    public MistRam(EntityType<? extends MistRam> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.23);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.25) {
            @Override
            public boolean canUse() { return !staying && super.canUse(); }
        });
        goalSelector.addGoal(1, new StayGoal());
        // Parado por ordem, ainda pasta onde está: sem isto, nunca mais teria lã.
        goalSelector.addGoal(0, new EatDreamGrassGoal(this) {
            @Override
            public boolean canUse() { return staying && !isVehicle() && super.canUse(); }
        });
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

    /** Metade dos rebanhos que nascem com o mundo traz um Insone no meio. O primeiro do grupo chega sem {@code groupData}. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        boolean herd = groupData == null && reason == EntitySpawnReason.CHUNK_GENERATION && level.getLevel().getGameRules().get(GameRules.SPAWN_MONSTERS);
        if (herd && difficulty.getDifficulty() != Difficulty.PEACEFUL && Math.hypot(getX(), getZ()) >= SomniumEntities.DREAM_SAFE_RADIUS && random.nextBoolean()) {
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
        if (stack.is(SomniumBlocks.GIANT_SPECTRAL_LAVENDER.asItem()) && !isTrusting() && !isBaby()) return befriend(player, stack);
        if (!stack.is(Items.SHEARS)) {
            if (isTrusting() && !isFood(stack) && hand == InteractionHand.MAIN_HAND) {
                if (player.isSecondaryUseActive() && isOwnedBy(player)) return toggleStay(player);
                if (isSaddled() && !isVehicle() && !player.isSecondaryUseActive()) return mount(player);
            }
            return super.mobInteract(player, hand);
        }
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

    /** Morto sem lã, não dá lã. A sela cai do mesmo jeito. */
    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean byPlayer) { if (!isSheared()) super.dropFromLootTable(level, source, byPlayer); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHEARED, false);
        builder.define(TRUSTING, false);
        builder.define(GLIDING, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Sheared", isSheared());
        if (!isTrusting()) return;
        output.putBoolean("Trusting", true);
        output.putBoolean("Staying", staying);
        output.putLong("NextReturn", nextReturn);
        output.storeNullable("Firm", Vec3.CODEC, firm);
        EntityReference.store(owner, output, "Owner");
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(SHEARED, input.getBooleanOr("Sheared", false));
        entityData.set(TRUSTING, input.getBooleanOr("Trusting", false));
        staying = input.getBooleanOr("Staying", false);
        nextReturn = input.getLongOr("NextReturn", 0);
        firm = input.read("Firm", Vec3.CODEC).orElse(null);
        owner = EntityReference.read(input, "Owner");
    }

    // Amizade

    public boolean isTrusting() { return entityData.get(TRUSTING); }

    @Override
    public @Nullable EntityReference<LivingEntity> getOwnerReference() { return owner; }

    public boolean isOwnedBy(Player player) { return owner != null && owner.matches(player); }

    public boolean isStaying() { return staying; }

    private InteractionResult befriend(Player player, ItemStack lavender) {
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        lavender.consume(1, player);
        if (random.nextInt(TRUST_ODDS) == 0) trust(player);
        else level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.4, getZ(), 7, 0.4, 0.2, 0.4, 0.01);
        return InteractionResult.SUCCESS_SERVER;
    }

    public void trust(Player player) {
        owner = EntityReference.of((LivingEntity) player);
        entityData.set(TRUSTING, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(TAMED_HEALTH);
        setHealth(TAMED_HEALTH);
        setPersistenceRequired();
        setNoAi(false); // o da Clareira falsa é estátua até alguém fazer amizade
        getNavigation().stop();
        if (level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 7, 0.4, 0.2, 0.4, 0);
        playSound(SomniumSounds.of("entity.mist_ram.ambient"), 1, 1.3F);
    }

    private InteractionResult toggleStay(Player player) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        staying = !staying;
        player.sendOverlayMessage(Component.translatable(staying ? "somnium_insomnia_plane.mist_ram.stays" : "somnium_insomnia_plane.mist_ram.wanders"));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** O Sino de Mão do dono o traz para perto, em névoa: entre ilhas não há caminho a pé. */
    public boolean hearOwner(ServerLevel level, ServerPlayer player) {
        if (!isOwnedBy(player) || isVehicle() || isPassenger() || !isAlive() || distanceTo(player) <= CALL_NEAR) return false;
        Vec3 spot = around(level, player.position(), 1.5, CALL_REACH);
        if (spot == null) return false;
        staying = false;
        dropLeash();
        appear(level, spot);
        return true;
    }

    /** Parado onde o dono mandou, até ouvir outra coisa. */
    private class StayGoal extends Goal {
        StayGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP)); }

        @Override
        public boolean canUse() { return staying && !isVehicle() && !isInWater() && !isInLove(); }

        @Override
        public void start() { getNavigation().stop(); }
    }

    // Sela e montaria

    @Override
    public boolean canUseSlot(EquipmentSlot slot) { return slot != EquipmentSlot.SADDLE ? super.canUseSlot(slot) : isAlive() && !isBaby() && isTrusting(); }

    @Override
    public Holder<SoundEvent> getSaddleEquipSound() { return Saddleable.DEFAULT_EQUIP_SOUND; }

    /** Primeiro a lã; a tesoura só tira a sela de quem já está tosado. */
    @Override
    protected boolean canShearEquipment(Player player) { return isSheared() && !isVehicle() && super.canShearEquipment(player); }

    private InteractionResult mount(Player player) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        staying = false;
        firm = position();
        player.setYRot(getYRot());
        player.setXRot(getXRot());
        player.startRiding(this);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() { return isSaddled() && getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger(); }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) { return new Vec3(player.xxa * SIDEWAYS, 0, player.zza > 0 ? player.zza : player.zza * BACKWARDS); }

    @Override
    protected float getRiddenSpeed(Player player) { return RIDDEN_SPEED; }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (!isLocalInstanceAuthoritative()) return;
        if (onGround()) {
            glided = 0;
            if (jumpScale > 0) {
                Vec3 motion = getDeltaMovement(), ahead = Vec3.directionFromRotation(0, getYRot()).scale(input.z > 0 ? 0.2 * jumpScale : 0);
                setDeltaMovement(motion.x + ahead.x, JUMP_SPEED * jumpScale, motion.z + ahead.z);
                needsSync = true;
            }
            jumpScale = 0;
        } else if (!isInWater()) {
            // No ar ele não perde o embalo: o que vale no chão, cerca de 0,35 bloco por tick, já descontado o arrasto.
            Vec3 motion = getDeltaMovement(), way = Vec3.directionFromRotation(0, getYRot()).scale(input.z > 0 ? AIR_SPEED : 0);
            boolean glides = player.isJumping() && motion.y < 0 && glided < GLIDE_TICKS;
            if (glides) glided++;
            setDeltaMovement(motion.x + (way.x - motion.x) * AIR_TURN, glides ? Math.max(motion.y, -GLIDE_FALL) : motion.y, motion.z + (way.z - motion.z) * AIR_TURN);
        }
    }

    /** Passar do ponto não tira força, ao contrário do cavalo: aqui, um pulo fraco é uma queda no vazio. */
    @Override
    public void onPlayerJump(int power) { if (canJump()) jumpScale = Math.min(1, 0.5F + 0.5F * power / FULL_CHARGE); }

    /** Só do chão: no ar, a mesma tecla plana. */
    @Override
    public boolean canJump() { return isSaddled() && onGround(); }

    @Override
    public void handleStartJump(int power) { playSound(SoundEvents.HORSE_JUMP, 0.4F, 1.4F); }

    @Override
    public void handleStopJump() {}

    /** Quem confia não se fere ao cair, nem fere quem leva. */
    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) { return !isTrusting() && super.causeFallDamage(distance, factor, source); }

    /** Para a animação: no ar há mais de um instante, com alguém nas costas. */
    public boolean isGliding() { return entityData.get(GLIDING); }

    /** Fora do passo da inteligência: o jogo o pula enquanto um jogador conduz. */
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) watchGround(level);
    }

    private void watchGround(ServerLevel level) {
        boolean carried = getControllingPassenger() != null, standing = !level.noCollision(this, getBoundingBox().move(0, -0.2, 0));
        entityData.set(GLIDING, carried && !standing && getY() < yo);
        watchLeap(level, standing);
        // Também sozinho: quem salta fora no meio do vão não pode perder o Carneiro.
        if (!isTrusting()) return;
        if (standing) {
            if (tickCount % FIRM_EVERY == 0 && fits(level, position())) firm = position();
        } else if (getY() < LOWEST && level.dimension() == Somnium.INSOMNIA_PLANE && firm != null && level.getGameTime() >= nextReturn) comeBack(level);
    }

    private void watchLeap(ServerLevel level, boolean standing) {
        if (!(getControllingPassenger() instanceof ServerPlayer rider)) takeoff = null;
        else if (standing) {
            if (leaping && takeoff != null && gap(level, takeoff, position()) >= LEAP - 0.1) SomniumTriggers.RAM_LEAP.trigger(rider);
            takeoff = position();
        }
        leaping = !standing;
    }

    /** O maior trecho sem chão entre os dois pontos: planar baixo sobre a relva não é vencer um vão. */
    private double gap(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        double length = way.length(), step = 0.05, edge = getBbWidth() / 2, open = 0, widest = 0;
        if (length < LEAP - getBbWidth()) return 0;
        int top = Mth.floor(Math.max(from.y, to.y)), bottom = Mth.floor(Math.min(from.y, to.y)) - LEAP_DEPTH;
        // Nas duas pontas ele se apoia pela beira, com o centro já sobre o vão.
        for (double at = -edge; at <= length + edge; at += step) {
            Vec3 spot = from.add(way.scale(at / length));
            boolean ground = false;
            for (int y = top; y >= bottom && !ground; y--) ground = !level.getBlockState(BlockPos.containing(spot.x, y, spot.z)).isAir();
            open = ground ? 0 : open + step;
            widest = Math.max(widest, open);
        }
        return widest;
    }

    /** Os dois se desfazem e voltam ao último chão. */
    private void comeBack(ServerLevel level) {
        Vec3 spot = fits(level, firm) ? firm : null;
        for (int reach = 6; reach <= WIDEST && spot == null; reach *= 2) spot = around(level, firm, 0, reach);
        if (spot == null) return; // nunca dentro de um bloco: tenta de novo no tick seguinte
        nextReturn = level.getGameTime() + RETURN_COOLDOWN;
        appear(level, spot);
        for (var passenger : getPassengers()) passenger.resetFallDistance();
    }

    // Dissolução

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive() && !isVehicle() && source.getEntity() != null && level.getGameTime() >= nextDissolve && dissolve(level)) nextDissolve = level.getGameTime() + DISSOLVE_COOLDOWN + 1;
        return hurt;
    }

    private boolean dissolve(ServerLevel level) {
        Vec3 spot = around(level, position(), DISSOLVE_MIN, DISSOLVE_MAX);
        if (spot == null) return false;
        stopRiding();
        appear(level, spot);
        return true;
    }

    /** Um chão livre a esta distância, sorteado. */
    private @Nullable Vec3 around(ServerLevel level, Vec3 from, double min, double max) {
        for (int i = 0; i < DISSOLVE_ATTEMPTS; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = min + random.nextDouble() * (max - min);
            BlockPos column = BlockPos.containing(from.x + Math.cos(angle) * distance, from.y, from.z + Math.sin(angle) * distance);
            for (int dy = 3; dy >= -3; dy--) {
                Vec3 to = Vec3.atBottomCenterOf(column.above(dy));
                double moved = to.distanceTo(from);
                if (moved >= min && moved <= max && fits(level, to)) return to;
            }
        }
        return null;
    }

    /** Se cabe ali em pé, com quem leva nas costas. */
    private boolean fits(ServerLevel level, Vec3 to) {
        BlockPos floor = BlockPos.containing(to.x, to.y - 0.2, to.z);
        if (!level.isLoaded(floor) || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) return false;
        AABB box = getDimensions(getPose()).makeBoundingBox(to);
        if (isVehicle()) box = box.setMaxY(box.maxY + RIDER_ROOM);
        return level.noCollision(this, box) && !level.containsAnyLiquid(box);
    }

    private void appear(ServerLevel level, Vec3 to) {
        mist(level, position());
        // Com alguém conduzindo, a posição é do cliente dele: só o teletransporte completo o avisa.
        teleportTo(level, to.x, to.y, to.z, Set.of(), getYRot(), getXRot(), false);
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        dissolvedAt = level.getGameTime();
        takeoff = null;
        getNavigation().stop();
        mist(level, to);
        level.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.3F, 1.6F);
        triggerAnim("action", "dissolve");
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
        controllers.add(new AnimationController<MistRam>("move", 5, test -> isNoAi() ? PlayState.STOP : test.setAndContinue(isGliding() ? GLIDE : !test.isMoving() ? IDLE : isVehicle() ? GALLOP : WALK)),
            new AnimationController<MistRam>("action", 2, test -> PlayState.STOP)
                .triggerableAnim("eat", RawAnimation.begin().thenPlay("eat"))
                .triggerableAnim("dissolve", RawAnimation.begin().thenPlay("dissolve")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
