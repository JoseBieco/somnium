package dev.somnium.boss.bogeyman;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.attack.Grab;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** O braço que sai de baixo da cama. A posição é a da mão; a manga vai dela até a beira. Um golpe nele, ou a luz, o desfaz. */
public class GrabbingArm extends Entity implements GeoEntity {
    private static final double SPEED = 0.4, PULL = 0.35, ARRIVED = 0.8, SLACK = 3;
    private static final float TURN = 5;
    private static final int LIFE_TICKS = 40, PULL_TICKS = 60;
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("crawl"), HOLD = RawAnimation.begin().thenPlayAndHold("hold");
    private static final EntityDataAccessor<Vector3fc> ROOT = SynchedEntityData.defineId(GrabbingArm.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.defineId(GrabbingArm.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Bogeyman boss;
    private @Nullable ServerPlayer held;
    private int heldTicks;

    public GrabbingArm(EntityType<? extends GrabbingArm> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** O ponto da beira da cama mais perto de {@code target}, no chão. */
    public static Vec3 edge(AABB bed, Vec3 target) {
        double x = Math.clamp(target.x, bed.minX + 0.5, bed.maxX - 0.5), z = Math.clamp(target.z, bed.minZ + 0.5, bed.maxZ - 0.5);
        return Math.abs(target.x - x) > Math.abs(target.z - z) ? new Vec3(target.x > x ? bed.maxX : bed.minX, bed.minY, z) : new Vec3(x, bed.minY, target.z > z ? bed.maxZ : bed.minZ);
    }

    public static GrabbingArm reach(ServerLevel level, Bogeyman boss, AABB bed, Vec3 target) {
        var arm = new GrabbingArm(SomniumEntities.GRABBING_ARM, level);
        Vec3 root = edge(bed, target);
        arm.boss = boss;
        arm.entityData.set(ROOT, root.toVector3f());
        arm.snapTo(root.x, root.y, root.z, toward(target.subtract(root)), 0);
        level.addFreshEntity(arm);
        return arm;
    }

    public static void dust(ServerLevel level, Vec3 at) { level.sendParticles(ParticleTypes.SQUID_INK, true, true, at.x, at.y + 0.2, at.z, 6, 0.5, 0.1, 0.5, 0.01); }

    private static float toward(Vec3 way) { return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90; }

    public Vec3 root() { return new Vec3(new Vector3f(entityData.get(ROOT))); }

    public boolean isHolding() { return entityData.get(HOLDING); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<GrabbingArm>("move", 2, test -> test.setAndContinue(isHolding() ? HOLD : CRAWL))); }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(ROOT, new Vector3f());
        data.define(HOLDING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (boss == null || !boss.isAlive() || boss.isRemoved()) discard();
        else if (held != null) pull(level, held);
        else crawl(level);
    }

    private boolean isLit(ServerLevel level, Vec3 at) { return level.getBrightness(LightLayer.BLOCK, BlockPos.containing(at.x, at.y + 0.1, at.z)) >= BogeymanRules.LIT; }

    private void crawl(ServerLevel level) {
        var target = boss.target();
        if (target != null) setYRot(Mth.approachDegrees(getYRot(), toward(target.position().subtract(position())), TURN));
        Vec3 next = position().add(Vec3.directionFromRotation(0, getYRot()).scale(SPEED));
        BlockPos pos = BlockPos.containing(next.x, next.y + 0.1, next.z);
        if (tickCount > LIFE_TICKS || next.distanceTo(root()) > Grab.REACH || isLit(level, next) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            letGo(level);
            return;
        }
        setPos(next);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox(), player -> player.isAlive() && !player.isSpectator() && !player.isCreative())) {
            player.stopRiding();
            held = player;
            entityData.set(HOLDING, true);
            playSound(Bogeyman.sound("seize"), 1.5F, 1);
            return;
        }
    }

    /** O jogador é levado pela velocidade: ele ainda pode se debater para um lado. */
    private void pull(ServerLevel level, ServerPlayer player) {
        Vec3 way = root().subtract(player.position()).multiply(1, 0, 1);
        boolean lost = !player.isAlive() || player.isRemoved() || player.level() != level || player.isPassenger() || player.position().distanceTo(position()) > SLACK || ++heldTicks > PULL_TICKS;
        if (lost || isLit(level, player.position())) {
            letGo(level);
            return;
        }
        setPos(player.getX(), player.getY(), player.getZ());
        setYRot(toward(way.reverse()));
        if (way.length() <= ARRIVED) {
            boss.strike(level, player, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MOB_ATTACK), this, boss), Attack.GRAB);
            letGo(level);
            return;
        }
        Vec3 speed = way.normalize().scale(PULL);
        player.setDeltaMovement(speed.x, Math.min(player.getDeltaMovement().y, 0.1), speed.z);
        player.syncVelocity = true;
    }

    private void letGo(ServerLevel level) {
        dust(level, position());
        discard();
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public float getPickRadius() { return 0.3F; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!(source.getEntity() instanceof ServerPlayer) || isRemoved()) return false;
        playSound(Bogeyman.sound("hurt"), 1.5F, 1.3F);
        letGo(level);
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
