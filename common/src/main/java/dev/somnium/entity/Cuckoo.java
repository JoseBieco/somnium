package dev.somnium.entity;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.time.TimeZones;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Casa de relógio que não anda. De tempos em tempos o pássaro salta de dentro, e só então ela apanha de verdade. */
public class Cuckoo extends TruceMob {
    public static final int CYCLE = 100, OUT = 40, WARNING = 20;
    public static final double REACH = 12;
    private static final int LEAP = 10, TURN = 20;
    private static final float CLOSED_DAMAGE = 0.25F;
    /** Folga entre o pássaro e a parede em que ele para. */
    private static final double MARGIN = 0.3;
    private static final EntityDataAccessor<Boolean> IS_OUT = SynchedEntityData.defineId(Cuckoo.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_WARNING = SynchedEntityData.defineId(Cuckoo.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WARN = RawAnimation.begin().thenLoop("warning"), OPEN = RawAnimation.begin().thenLoop("out");

    /** Anda no ritmo da zona de tempo em que a casa está. */
    private double clock;
    private @Nullable CuckooBird bird;
    private Vec3 goal = Vec3.ZERO;

    public Cuckoo(EntityType<? extends Cuckoo> type, Level level) { super(type, level, Truce.NIGHTMARE); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, REACH);
    }

    public boolean isOut() { return entityData.get(IS_OUT); }

    public boolean isWarning() { return entityData.get(IS_WARNING); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(IS_OUT, false);
        data.define(IS_WARNING, false);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        double factor = TimeZones.factorOf(this);
        clock += factor;
        if (isOut()) {
            if (clock < OUT) fly();
            else goIn();
            return;
        }
        if (clock < CYCLE - WARNING) return;
        ServerPlayer prey = prey(level);
        if (!isWarning()) {
            if (prey == null) {
                clock = CYCLE - WARNING; // espera alguém chegar
                return;
            }
            entityData.set(IS_WARNING, true);
            playSound(SomniumSounds.of("entity.cuckoo.warning"), 1.2F, (float) factor);
        }
        if (prey != null) setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(prey.getZ() - getZ(), prey.getX() - getX()) * Mth.RAD_TO_DEG) - 90, TURN));
        if (clock < CYCLE) return;
        entityData.set(IS_WARNING, false);
        clock -= CYCLE;
        if (prey != null) leap(level, prey);
    }

    private void leap(ServerLevel level, ServerPlayer prey) {
        Vec3 door = getEyePosition(), way = prey.getBoundingBox().getCenter().subtract(door);
        var wall = level.clip(new ClipContext(door, door.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        goal = wall.getType() == HitResult.Type.MISS ? way : way.normalize().scale(Math.max(wall.getLocation().distanceTo(door) - MARGIN, 0));
        bird = new CuckooBird(SomniumEntities.CUCKOO_BIRD, level);
        bird.release(this, door);
        level.addFreshEntity(bird);
        entityData.set(IS_OUT, true);
        playSound(SomniumSounds.of("entity.cuckoo.pop"), 1.2F, 1);
    }

    /** Vai em {@value #LEAP} ticks, paira e volta no mesmo tempo. */
    private void fly() {
        if (bird != null) bird.flyTo(getEyePosition().add(goal.scale(Math.clamp(Math.min(clock, OUT - clock) / LEAP, 0, 1))));
    }

    private void goIn() {
        entityData.set(IS_OUT, false);
        if (bird != null) bird.discard();
        bird = null;
    }

    private @Nullable ServerPlayer prey(ServerLevel level) {
        ServerPlayer nearest = null;
        for (ServerPlayer player : level.players()) {
            double distance = distanceTo(player);
            if (distance <= REACH && (nearest == null || distance < distanceTo(nearest)) && isPrey(player) && hasLineOfSight(player)) nearest = player;
        }
        return nearest;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, isOut() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? damage : dev.somnium.boss.watchmaker.Echo.once(source, damage, damage * CLOSED_DAMAGE));
    }

    @Override
    protected BodyRotationControl createBodyControl() { return new FixedBody(this); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void pushEntities() {}

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.cuckoo.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.cuckoo.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.cuckoo.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<Cuckoo>movement(cuckoo -> cuckoo.isOut() ? OPEN : cuckoo.isWarning() ? WARN : IDLE));
    }
}
