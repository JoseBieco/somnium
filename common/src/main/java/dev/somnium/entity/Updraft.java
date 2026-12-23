package dev.somnium.entity;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Coluna de ar que sobe. A posição é o centro da base. */
public class Updraft extends Entity {
    public static final int PERMANENT = -1;
    public static final double RADIUS = 1.5, HEIGHT = 24;
    private static final double LIFT = 0.1, MAX_SPEED = 0.5;
    /** Quem sobe passa um pouco do topo, e ali também precisa da Queda Lenta quando a coluna acaba. */
    private static final double OVERSHOOT = 3;
    private static final int SLOW_FALL_TICKS = 120, LANDING_TICKS = 60;

    private int lifetime = PERMANENT;

    public Updraft(EntityType<? extends Updraft> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static Updraft spawn(ServerLevel level, Vec3 base, int lifetimeTicks) {
        Updraft draft = new Updraft(SomniumEntities.UPDRAFT, level);
        draft.lifetime = lifetimeTicks;
        draft.setPos(base);
        level.addFreshEntity(draft);
        return draft;
    }

    @Override
    public void tick() {
        super.tick();
        for (Entity entity : level().getEntities(this, getBoundingBox(), this::lifts)) lift(entity);
        if (level().isClientSide()) particles();
        // As da arena servem para voltar à luta: quem sai delas para o piso não pode chegar ferido.
        else if (lifetime == PERMANENT) level().getEntitiesOfClass(Player.class, getBoundingBox(), this::lifts).forEach(player -> player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LANDING_TICKS, 0, true, false)));
        else if (tickCount >= lifetime) {
            for (Entity entity : level().getEntities(this, getBoundingBox().expandTowards(0, OVERSHOOT, 0), this::lifts))
                if (entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_TICKS));
            discard();
        }
    }

    private boolean lifts(Entity entity) {
        double dx = entity.getX() - getX(), dz = entity.getZ() - getZ();
        return dx * dx + dz * dz <= RADIUS * RADIUS && !entity.isSpectator() && !entity.isNoGravity() && !(entity instanceof Player player && player.getAbilities().flying);
    }

    private static void lift(Entity entity) {
        entity.resetFallDistance();
        // O jogador se move no próprio cliente; o servidor só não pode tomar a subida por voo proibido.
        if (entity instanceof ServerPlayer player) player.connection.resetFlyingTicks();
        if (!entity.isLocalInstanceAuthoritative()) return;
        Vec3 speed = entity.getDeltaMovement();
        entity.setDeltaMovement(speed.x, Math.min(speed.y + LIFT, MAX_SPEED), speed.z);
    }

    private void particles() {
        for (int i = 0; i < 4; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = Math.sqrt(random.nextDouble()) * RADIUS;
            level().addParticle(ParticleTypes.CLOUD, true, true, getX() + Math.cos(angle) * distance, getY() + random.nextDouble() * (HEIGHT - 3), getZ() + Math.sin(angle) * distance, 0, 0.35, 0);
        }
    }

    @Override
    public boolean shouldBeSaved() { return lifetime == PERMANENT && super.shouldBeSaved(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }

    @Override
    public boolean isIgnoringBlockTriggers() { return true; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
