package dev.somnium.entity;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Areia prateada do Phantom Abissal. */
public class SandBolt extends ThrowableItemProjectile {
    static final float DAMAGE = 5;
    private static final float SPEED = 1.4F;
    private static final int SLOW_TICKS = 60;

    public SandBolt(EntityType<? extends SandBolt> type, Level level) {
        super(type, level);
    }

    public static void shoot(ServerLevel level, LivingEntity owner, LivingEntity target) {
        var bolt = new SandBolt(SomniumEntities.SAND_BOLT, level);
        bolt.setItem(new ItemStack(SomniumBlocks.TIME_SAND));
        launch(level, bolt, owner, new Vec3(owner.getX(), owner.getEyeY() - 0.2, owner.getZ()), target);
    }

    static void launch(ServerLevel level, ThrowableItemProjectile bolt, LivingEntity owner, Vec3 from, LivingEntity target) {
        bolt.setOwner(owner);
        bolt.setPos(from);
        Vec3 way = target.getBoundingBox().getCenter().subtract(bolt.position());
        double ticks = way.length() / SPEED;
        way = way.add(0, bolt.getGravity() * ticks * ticks / 2, 0); // compensa a queda no caminho
        bolt.shoot(way.x, way.y, way.z, SPEED, 1);
        level.addFreshEntity(bolt);
    }

    @Override
    protected Item getDefaultItem() { return SomniumBlocks.TIME_SAND.asItem(); }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && hit.getEntity().hurtServer(level, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE)
            && hit.getEntity() instanceof LivingEntity victim) victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS), getOwner());
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) discard();
    }
}
