package dev.somnium.entity;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Lágrima do Olho da Casca. */
public class EyeTear extends ThrowableItemProjectile {
    private static final float DAMAGE = 4;

    public EyeTear(EntityType<? extends EyeTear> type, Level level) { super(type, level); }

    static void shoot(ServerLevel level, LivingEntity owner, LivingEntity target) {
        var tear = new EyeTear(SomniumEntities.EYE_TEAR, level);
        tear.setItem(new ItemStack(Items.GHAST_TEAR));
        SandBolt.launch(level, tear, owner, owner.getEyePosition(), target);
    }

    @Override
    protected Item getDefaultItem() { return Items.GHAST_TEAR; }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level) hit.getEntity().hurtServer(level, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) discard();
    }
}
