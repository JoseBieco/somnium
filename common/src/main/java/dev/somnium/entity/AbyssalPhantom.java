package dev.somnium.entity;

import dev.somnium.registry.SomniumSounds;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Voa em círculos sobre o alvo e atira areia. Não mergulha como o Phantom comum. */
public class AbyssalPhantom extends NightmareMonster {
    public static final double WARD = 12;
    private static final double ORBIT = 16, HEIGHT = 10, SPEED = 0.4;
    private static final int SHOT_INTERVAL = 60;
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    private @Nullable Vec3 home;
    private int direction;
    private int nextShot = SHOT_INTERVAL;

    public AbyssalPhantom(EntityType<? extends AbyssalPhantom> type, Level level) {
        super(type, level);
        xpReward = 8;
        setNoGravity(true);
        direction = random.nextBoolean() ? 1 : -1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, SandBolt.DAMAGE).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target != null) home = target.position();
        else if (home == null) home = position().subtract(0, HEIGHT, 0);
        if (horizontalCollision) direction = -direction;
        // O próximo ponto fica 30° à frente de onde ele está no círculo.
        double angle = Math.atan2(getZ() - home.z, getX() - home.x) + direction * Math.PI / 6;
        Vec3 way = home.add(Math.cos(angle) * ORBIT, HEIGHT, Math.sin(angle) * ORBIT).subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(Math.min(SPEED, way.length())), 0.2));
        Vec3 motion = getDeltaMovement();
        if (motion.horizontalDistanceSqr() > 1.0E-4) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90, 10));
            yBodyRot = yHeadRot = getYRot();
        }
        if (nextShot > 0) nextShot--;
        if (nextShot == 0 && target != null && target.isAlive() && hasLineOfSight(target)) {
            nextShot = SHOT_INTERVAL;
            SandBolt.shoot(level, this, target);
            triggerAnim("action", "shoot");
            playSound(SomniumSounds.of("entity.abyssal_phantom.shoot"), 2, 1);
        }
    }

    @Override
    public void travel(Vec3 input) { move(MoverType.SELF, getDeltaMovement()); }

    @Override
    public void move(MoverType type, Vec3 step) {
        super.move(type, level() instanceof ServerLevel level && type == MoverType.SELF ? LavenderWard.steer(level, position(), step, WARD) : step);
    }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.abyssal_phantom.ambient"); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.abyssal_phantom.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.abyssal_phantom.death"); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(movement(phantom -> FLY),
            new AnimationController<AbyssalPhantom>("action", 2, test -> PlayState.STOP).triggerableAnim("shoot", RawAnimation.begin().thenPlay("shoot")));
    }
}
