package dev.somnium.boss.bogeyman;

import java.util.HashSet;
import java.util.Set;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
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
import org.jspecify.annotations.Nullable;

/** Uma mão de sombra que corre pelo chão e vira devagar atrás do jogador. Morre no primeiro chão iluminado. */
public class ShadowHand extends Entity implements GeoEntity {
    private static final int LIFE_TICKS = 60;
    private static final double SPEED = 0.3;
    private static final float TURN = 2;
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("crawl");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Set<ServerPlayer> hurt = new HashSet<>();
    private @Nullable Bogeyman boss;

    public ShadowHand(EntityType<? extends ShadowHand> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Sai da beira da cama mais próxima do alvo, desviada em {@code spread} graus. */
    public static void reach(ServerLevel level, Bogeyman boss, AABB bed, Vec3 target, float spread) {
        var hand = new ShadowHand(SomniumEntities.SHADOW_HAND, level);
        hand.boss = boss;
        double x = Math.clamp(target.x, bed.minX + 0.5, bed.maxX - 0.5), z = Math.clamp(target.z, bed.minZ + 0.5, bed.maxZ - 0.5);
        hand.snapTo(x, bed.minY, z, toward(target.x - x, target.z - z) + spread, 0);
        level.addFreshEntity(hand);
    }

    private static float toward(double x, double z) { return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<ShadowHand>("move", 0, test -> test.setAndContinue(CRAWL))); }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (boss == null || boss.isRemoved() || !boss.isAlive() || tickCount > LIFE_TICKS) {
            discard();
            return;
        }
        var target = boss.target();
        if (target != null) setYRot(Mth.approachDegrees(getYRot(), toward(target.getX() - getX(), target.getZ() - getZ()), TURN));
        Vec3 next = position().add(Vec3.directionFromRotation(0, getYRot()).scale(SPEED));
        BlockPos pos = BlockPos.containing(next.x, next.y + 0.1, next.z);
        if (level.getBrightness(LightLayer.BLOCK, pos) >= BogeymanRules.LIT || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.1, getZ(), 8, 0.3, 0, 0.3, 0.02);
            discard();
            return;
        }
        setPos(next);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox(), player -> player.isAlive() && !player.isSpectator()))
            if (hurt.add(player)) player.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MOB_ATTACK), this, boss), BogeymanRules.damage(Attack.HANDS));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
