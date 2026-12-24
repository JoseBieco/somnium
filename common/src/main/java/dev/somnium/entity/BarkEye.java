package dev.somnium.entity;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Olho preso ao tronco. Fechado, passa por enfeite da casca; aberto, chora em quem vê e chama os outros. */
public class BarkEye extends TruceMob {
    public static final double SIGHT = 16;
    private static final int FIRST_TEAR = 20, TEAR_INTERVAL = 50, CLOSE_TICKS = 20, TRUNK_CHECK = 10;
    /** Do meio do tronco ao meio do Olho, com as costas encostadas na casca. */
    private static final double OFFSET = 0.9, HEIGHT = 0.1;
    /** Cosseno do maior ângulo em que ele vê. */
    private static final double VIEW = 0.3;
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(BarkEye.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CLOSED = RawAnimation.begin().thenLoop("closed"), WATCH = RawAnimation.begin().thenLoop("open");

    private @Nullable Direction face;
    private int watching, unseen;

    public BarkEye(EntityType<? extends BarkEye> type, Level level) {
        super(type, level, Truce.NIGHTMARE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, SIGHT);
    }

    /** Prende-o a este lado do tronco. */
    public void attach(BlockPos log, Direction face) {
        this.face = face;
        Vec3 at = Vec3.atBottomCenterOf(log).add(face.getStepX() * OFFSET, HEIGHT, face.getStepZ() * OFFSET);
        snapTo(at.x, at.y, at.z, face.toYRot(), 0);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    public boolean isOpen() { return entityData.get(OPEN); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OPEN, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (face != null) output.putInt("Face", face.get2DDataValue());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getInt("Face").ifPresent(value -> face = Direction.from2DDataValue(value));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) {
            if (face == null) findTrunk(level);
            if (face == null || tickCount % TRUNK_CHECK == 0 && isTrunkGone(level)) {
                fall(level);
                return;
            }
        }
    }

    private boolean isTrunkGone(ServerLevel level) {
        BlockPos log = blockPosition().relative(face.getOpposite());
        return level.isLoaded(log) && !level.getBlockState(log).is(BlockTags.LOGS);
    }

    /** Veio de um ovo ou de um comando: serve qualquer tronco encostado. */
    private void findTrunk(ServerLevel level) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos log = blockPosition().relative(side);
            if (!level.getBlockState(log).is(BlockTags.LOGS)) continue;
            attach(log, side.getOpposite());
            return;
        }
    }

    private void fall(ServerLevel level) {
        Vec3 at = getBoundingBox().getCenter();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SomniumBlocks.PARALYSIS_LOG.defaultBlockState()), at.x, at.y, at.z, 20, 0.2, 0.2, 0.2, 0);
        playSound(getDeathSound(), 1, 1);
        discard();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        ServerPlayer prey = prey(level);
        if (prey == null) {
            if (isOpen() && ++unseen > CLOSE_TICKS) entityData.set(OPEN, false);
            return;
        }
        unseen = 0;
        getLookControl().setLookAt(prey);
        if (!isOpen()) {
            entityData.set(OPEN, true);
            watching = 0;
            playSound(SomniumSounds.of("entity.bark_eye.open"), 1.2F, 1);
        }
        if (++watching < FIRST_TEAR || (watching - FIRST_TEAR) % TEAR_INTERVAL != 0) return;
        triggerAnim("action", "shoot");
        playSound(SomniumSounds.of("entity.bark_eye.shoot"), 1, 1);
        EyeTear.shoot(level, this, prey);
        // As Sentinelas não entram: elas já perseguem quem não as olha.
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SIGHT), mob -> (mob instanceof CrawlingPhantom || mob instanceof DistortedVex) && mob.isAlive() && mob.distanceTo(this) <= SIGHT))
            mob.setTarget(prey);
    }

    private @Nullable ServerPlayer prey(ServerLevel level) {
        if (face == null) return null;
        ServerPlayer nearest = null;
        for (ServerPlayer player : level.players()) {
            double distance = distanceTo(player);
            Vec3 way = player.getEyePosition().subtract(getEyePosition()).normalize();
            if (distance > SIGHT || way.dot(face.getUnitVec3()) < VIEW || nearest != null && distance >= distanceTo(nearest) || !isPrey(player) || !hasLineOfSight(player)) continue;
            nearest = player;
        }
        return nearest;
    }

    // Nada o tira do tronco.

    @Override
    protected BodyRotationControl createBodyControl() { return new FixedBody(this); }

    @Override
    public void move(MoverType type, Vec3 step) {}

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isPushedByFluid() { return false; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.bark_eye.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.bark_eye.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<BarkEye>movement(eye -> eye.isOpen() ? WATCH : CLOSED),
            new AnimationController<BarkEye>("action", 2, test -> PlayState.STOP).triggerableAnim("shoot", RawAnimation.begin().thenPlay("shoot")));
    }
}
