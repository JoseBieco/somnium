package dev.somnium.entity;

import java.util.EnumSet;

import dev.somnium.registry.SomniumSounds;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Quase invisível enquanto parado. Dá o bote em quem passa perto. */
public class CrawlingPhantom extends NightmareMonster {
    public static final double WARD = 8;
    private static final double REACH = 4, REACH_CROUCHING = 1.5;
    private static final int REVEALED_TICKS = 60, POUNCE_INTERVAL = 60, STROLL_INTERVAL = 400;
    private static final EntityDataAccessor<Boolean> CAMOUFLAGED = SynchedEntityData.defineId(CrawlingPhantom.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), CRAWL = RawAnimation.begin().thenLoop("crawl");

    private int revealed, nextPounce;
    private Vec3 lastPosition = Vec3.ZERO;

    public CrawlingPhantom(EntityType<? extends CrawlingPhantom> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.MOVEMENT_SPEED, 0.23);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PounceGoal());
        goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 1, 16));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.8, STROLL_INTERVAL));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CAMOUFLAGED, false);
    }

    public boolean isCamouflaged() { return entityData.get(CAMOUFLAGED); }

    /** Fica à vista por um tempo, mesmo parado. */
    public void reveal() { revealed = REVEALED_TICKS; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (revealed > 0) revealed--;
        if (nextPounce > 0) nextPounce--;
        entityData.set(CAMOUFLAGED, revealed == 0 && isAlive() && position().distanceToSqr(lastPosition) < 1.0E-5);
        lastPosition = position();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) reveal();
        return hurt;
    }

    @Override
    public void move(MoverType type, Vec3 step) {
        super.move(type, level() instanceof ServerLevel level && type == MoverType.SELF ? LavenderWard.steer(level, position(), step, WARD) : step);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.crawling_phantom.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.crawling_phantom.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(movement(phantom -> phantom.walkAnimation.speed() > 0.15F ? CRAWL : IDLE),
            new AnimationController<CrawlingPhantom>("action", 2, test -> PlayState.STOP).triggerableAnim("pounce", RawAnimation.begin().thenPlay("pounce")));
    }

    private class PounceGoal extends Goal {
        private static final int LIMIT = 15;
        private @Nullable Player prey;
        private int ticks;

        PounceGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (nextPounce > 0 || !onGround()) return false;
            ServerLevel level = (ServerLevel) level();
            prey = level.getNearestPlayer(getX(), getY(), getZ(), REACH, entity -> entity instanceof Player player && canAttack(player)
                && distanceTo(player) < (player.isDiscrete() ? REACH_CROUCHING : REACH) && !LavenderWard.blocks(level, player.position(), WARD) && hasLineOfSight(player));
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() { return ticks < LIMIT && prey != null && prey.isAlive(); }

        @Override
        public void start() {
            ticks = 0;
            Vec3 way = prey.position().subtract(position());
            setDeltaMovement(way.x / 5, 0.32, way.z / 5);
            needsSync = true;
            lookAt(prey, 180, 90);
            triggerAnim("action", "pounce");
            playSound(SomniumSounds.of("entity.crawling_phantom.pounce"), 1, 1);
            reveal();
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            ticks++;
            reveal();
            if (!getBoundingBox().inflate(0.4).intersects(prey.getBoundingBox())) return;
            doHurtTarget((ServerLevel) level(), prey);
            ticks = LIMIT;
        }

        @Override
        public void stop() {
            prey = null;
            nextPounce = POUNCE_INTERVAL;
        }
    }
}
