package dev.somnium.boss;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Agulha de Insônia: voa reto, sem cair. A dos clones atravessa a pessoa sem ferir. */
public class InsomniaNeedle extends ThrowableProjectile {
    private static final int COUNT = 5, LIFE_TICKS = 60;
    private static final double SPEED = 1.2, SPREAD = 10 * Mth.DEG_TO_RAD;
    private static final float DAMAGE = 7;

    private boolean harmless;

    public InsomniaNeedle(EntityType<? extends InsomniaNeedle> type, Level level) { super(type, level); }

    /** O leque inteiro, com a do meio em {@code aim}. */
    public static void fan(NightmareWeaver boss, Vec3 aim, boolean harmless) {
        if (!(boss.level() instanceof ServerLevel level)) return;
        Vec3 from = boss.position().add(0, 0.8, 0), way = aim.subtract(from).normalize().scale(SPEED);
        for (int i = 0; i < COUNT; i++) {
            var needle = new InsomniaNeedle(SomniumEntities.INSOMNIA_NEEDLE, level);
            needle.harmless = harmless;
            needle.setOwner(boss);
            needle.setPos(from);
            Vec3 speed = way.yRot((float) ((i - COUNT / 2) * SPREAD));
            needle.setDeltaMovement(speed);
            needle.setYRot((float) (Mth.atan2(speed.x, speed.z) * Mth.RAD_TO_DEG));
            needle.setXRot((float) (Mth.atan2(speed.y, speed.horizontalDistance()) * Mth.RAD_TO_DEG));
            level.addFreshEntity(needle);
        }
        boss.playSound(SoundEvents.CROSSBOW_SHOOT, WeaverSounds.ARENA, 0.6F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {}

    @Override
    protected double getDefaultGravity() { return 0; }

    @Override
    protected float getAirDrag() { return 1; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) level().addParticle(ParticleTypes.WITCH, getX(), getY(), getZ(), 0, 0, 0);
        else if (tickCount > LIFE_TICKS || getOwner() == null || getOwner().isRemoved()) discard();
    }

    @Override
    protected boolean canHitEntity(Entity entity) { return !(entity instanceof Enemy) && super.canHitEntity(entity); }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!harmless && level() instanceof ServerLevel level) hit.getEntity().hurtServer(level, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) discard();
    }
}
