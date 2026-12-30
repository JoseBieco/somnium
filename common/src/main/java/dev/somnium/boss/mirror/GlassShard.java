package dev.somnium.boss.mirror;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Um caco que voa em linha reta: do leque, atrás da moldura, ou da flecha que ele copiou. O escudo o apara. */
public class GlassShard extends BossProp<TheDouble> {
    private static final int LIFE_TICKS = 60;
    private static final double GRACE = 0.25;
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    private Vec3 step = Vec3.ZERO;
    private Attack by = Attack.SHARDS;

    public GlassShard(EntityType<? extends GlassShard> type, Level level) { super(type, level); }

    public static void fly(ServerLevel level, TheDouble boss, Vec3 from, Vec3 way, double speed, Attack by) {
        var shard = new GlassShard(SomniumEntities.GLASS_SHARD, level);
        shard.boss = boss;
        shard.by = by;
        shard.step = way.normalize().scale(speed);
        shard.snapTo(from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, 0);
        level.addFreshEntity(shard);
    }

    @Override
    protected void act(ServerLevel level, TheDouble boss) {
        if (tickCount > LIFE_TICKS || !boss.isFighting()) {
            discard();
            return;
        }
        Vec3 to = position().add(step);
        for (var player : boss.targets()) {
            if (player.getBoundingBox().inflate(GRACE).clip(position(), to).isEmpty() && !player.getBoundingBox().inflate(GRACE).contains(position())) continue;
            player.hurtServer(level, damageSources().mobProjectile(this, boss), DoubleRules.damage(by));
            burst(level);
            return;
        }
        if (level.clip(new ClipContext(position(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) burst(level);
        else setPos(to);
    }

    private void burst(ServerLevel level) {
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.05);
        discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<GlassShard>("fly", 0, test -> test.setAndContinue(FLY))); }
}
