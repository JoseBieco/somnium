package dev.somnium.boss.awake;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Uma peça de outro chefe na luta do Tecelão Desperto: o sino, a engrenagem ou a maré, conforme o tipo. */
public class BorrowedPiece extends BossProp<NightmareWeaver> {
    public enum Kind {
        /** Um golpe o cala. */
        BELL(0, "entity.waker.mute"), GEAR(WatchmakerRules.GEAR_HEALTH, "entity.master_gear.break"), /** Só se vê. */ TIDE(0, "");

        private final float health;
        private final String broken;

        Kind(float health, String broken) {
            this.health = health;
            this.broken = broken;
        }
    }

    private static final EntityDataAccessor<Boolean> BROKEN = SynchedEntityData.defineId(BorrowedPiece.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation TURN = RawAnimation.begin().thenLoop("turn"), STILL = RawAnimation.begin().thenLoop("broken"), ROLL = RawAnimation.begin().thenLoop("roll");

    private final Kind kind;
    private float health;

    public BorrowedPiece(EntityType<? extends BorrowedPiece> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        health = kind.health;
    }

    static BorrowedPiece raise(EntityType<BorrowedPiece> type, ServerLevel level, NightmareWeaver boss, Vec3 spot) {
        BorrowedPiece piece = type.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        piece.boss = boss;
        piece.setPos(spot);
        Vec3 way = Vec3.atBottomCenterOf(boss.center()).subtract(spot);
        piece.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
        piece.yRotO = piece.getYRot();
        level.addFreshEntity(piece);
        return piece;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(BROKEN, false); }

    public boolean isBroken() { return entityData.get(BROKEN); }

    @Override
    public boolean isPickable() { return kind != Kind.TIDE && !isBroken(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isPickable() || boss == null || !(source.getEntity() instanceof ServerPlayer player) || !WeaverArena.players(level, boss.center(), WeaverArena.REACH).contains(player)) return false;
        health -= damage;
        if (health > 0) {
            playSound(SomniumSounds.of("entity.master_gear.hit"), 1.5F, 1);
            return true;
        }
        entityData.set(BROKEN, true);
        playSound(SomniumSounds.of(kind.broken), 2, 1);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.5), getZ(), 40, 0.6, 0.6, 0.6, 0.4);
        if (boss.borrowed() != null) boss.borrowed().broke(boss, level);
        return true;
    }

    void vanish(ServerLevel level) {
        if (isRemoved()) return;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 30, 0.5, 0.8, 0.5, 0.05);
        discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<BorrowedPiece>("state", 3, test -> test.setAndContinue(kind == Kind.TIDE ? ROLL : isBroken() ? STILL : TURN))); }
}
