package dev.somnium.entity;

import java.util.EnumSet;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Passa por Carneiro de Névoa, mas nunca pisca nem come. De perto, abre a boca e investe. */
public class SleeplessRam extends TruceMob {
    private static final double REVEAL_RANGE = 3;
    /** Aceitou a Lavanda e espera o próximo toque, de quem acha que vai montar. Não vai para o disco: ele se cansa de esperar. */
    private long fooledUntil;
    public static final int FOOLED_TICKS = 600;
    private static final EntityDataAccessor<Boolean> REVEALED = SynchedEntityData.defineId(SleeplessRam.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
        IDLE_REVEALED = RawAnimation.begin().thenLoop("idle_revealed"), WALK_REVEALED = RawAnimation.begin().thenLoop("walk_revealed");

    public SleeplessRam(EntityType<? extends SleeplessRam> type, Level level) { super(type, level, Truce.DREAM); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.TEMPT_RANGE, 10);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        // Daqui para baixo é o que o Carneiro de Névoa faz, menos comer.
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> stack.is(MistRam.FOOD), false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() { return isRevealed() && super.canUse(); }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(REVEALED, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Revealed", isRevealed());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(REVEALED, input.getBooleanOr("Revealed", false));
    }

    private boolean isFooled() { return level().getGameTime() < fooledUntil; }

    /** Com a Lavanda Gigante na mão, ele deixa chegar perto. */
    private static boolean isOffering(Player player) { return player.isHolding(SomniumBlocks.GIANT_SPECTRAL_LAVENDER.asItem()); }

    /** Uma vez revelado, nunca mais se disfarça. */
    public boolean isRevealed() { return entityData.get(REVEALED); }

    @Override
    protected void provoked(ServerPlayer player) {
        entityData.set(REVEALED, true);
        super.provoked(player);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isRevealed()) return;
        for (ServerPlayer player : level.players())
            if (distanceTo(player) <= REVEAL_RANGE && isPrey(player) && !isOffering(player) && !isFooled() && hasLineOfSight(player)) {
                provoked(player);
                return;
            }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isRevealed() && !isFooled() && stack.is(SomniumBlocks.GIANT_SPECTRAL_LAVENDER.asItem())) {
            if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            stack.consume(1, player);
            fooledUntil = level.getGameTime() + FOOLED_TICKS;
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 7, 0.4, 0.2, 0.4, 0);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (isFooled() && !isRevealed()) {
            if (player instanceof ServerPlayer server) provoked(server);
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(Items.SHEARS)) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer server && !isRevealed() && isPrey(player)) provoked(server);
        return InteractionResult.CONSUME;
    }

    @Override
    protected SoundEvent getAmbientSound() { return SomniumSounds.of("entity.mist_ram.ambient"); }

    @Override
    public int getAmbientSoundInterval() { return 120; } // o dos animais

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SomniumSounds.of("entity.sleepless_ram.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return SomniumSounds.of("entity.sleepless_ram.death"); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.SHEEP_STEP, 0.15F, 1); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.<SleeplessRam>movement(ram -> ram.walkAnimation.speed() > 0.015F ? ram.isRevealed() ? WALK_REVEALED : WALK : ram.isRevealed() ? IDLE_REVEALED : IDLE),
            new AnimationController<SleeplessRam>("action", 2, test -> PlayState.STOP)
                .triggerableAnim("reveal", RawAnimation.begin().thenPlay("reveal"))
                .triggerableAnim("charge", RawAnimation.begin().thenPlay("charge")));
    }

    /** Avisa, corre em linha reta e descansa. */
    private class ChargeGoal extends Goal {
        private static final int WARNING = 20, REST = 40, LIMIT = 20;
        private static final double REACH = 10, SPEED = 0.6;
        private int wait, ticks;
        private Vec3 way = Vec3.ZERO, from = Vec3.ZERO;
        private boolean charging;

        ChargeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK)); }

        @Override
        public boolean canUse() { return isRevealed() && getTarget() != null; }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            wait = WARNING + 1;
            charging = false;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            if (charging) brake();
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (charging) {
                charge();
                return;
            }
            getLookControl().setLookAt(target, 30, 30);
            if (wait > WARNING) wait--;
            // Longe ou sem ver, chega mais perto antes de avisar.
            if (wait == WARNING) {
                if (distanceTo(target) > REACH || !hasLineOfSight(target)) {
                    getNavigation().moveTo(target, 1.3);
                    return;
                }
                getNavigation().stop();
                triggerAnim("action", "reveal");
                playSound(SomniumSounds.of("entity.sleepless_ram.reveal"), 1.2F, 1);
            }
            if (wait > WARNING || --wait > 0) return;
            way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            from = position();
            ticks = 0;
            charging = true;
            float turn = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
            setYRot(turn);
            setYBodyRot(turn);
            triggerAnim("action", "charge");
            playSound(SomniumSounds.of("entity.sleepless_ram.charge"), 1, 1);
        }

        private void charge() {
            for (Player player : level().players())
                if (isPrey(player) && getBoundingBox().inflate(0.3).intersects(player.getBoundingBox())) {
                    doHurtTarget((ServerLevel) level(), player);
                    brake();
                    return;
                }
            if (++ticks > LIMIT || horizontalCollision && ticks > 1 || position().distanceTo(from) >= REACH || onGround() && isLedge()) {
                brake();
                return;
            }
            setDeltaMovement(way.x * SPEED, getDeltaMovement().y, way.z * SPEED);
        }

        /** Nada para pisar, até 3 blocos abaixo, um passo adiante. */
        private boolean isLedge() {
            AABB ahead = getBoundingBox().move(way.scale(1.1));
            return level().noCollision(SleeplessRam.this, ahead.setMinY(ahead.minY - 3));
        }

        private void brake() {
            charging = false;
            wait = REST;
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }
}
