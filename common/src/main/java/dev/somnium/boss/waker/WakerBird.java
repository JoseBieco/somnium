package dev.somnium.boss.waker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.waker.WakerRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O cuco do Despertador: voa em linha reta. Um golpe o devolve ao dono. */
public class WakerBird extends WakerProp {
    public static final int STUN_TICKS = 50;
    private static final double SPEED = 0.65, FACE = 2.2, CHEST = 0.9;
    private static final int LIFE_TICKS = 60;
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    private Vec3 speed = Vec3.ZERO;
    private boolean returned;

    public WakerBird(EntityType<? extends WakerBird> type, Level level) { super(type, level); }

    public static WakerBird launch(ServerLevel level, Waker boss, Player target) {
        var bird = new WakerBird(SomniumEntities.WAKER_BIRD, level);
        bird.boss = boss;
        bird.setPos(boss.position().add(0, FACE, 0).add(Vec3.directionFromRotation(0, boss.getYRot()).scale(1.2)));
        bird.head(target.position().add(0, CHEST, 0));
        level.addFreshEntity(bird);
        return bird;
    }

    private void head(Vec3 to) {
        Vec3 way = to.subtract(getBoundingBox().getCenter());
        speed = way.normalize().scale(SPEED);
        setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        tickCount = 0;
    }

    @Override
    protected void act(ServerLevel level, Waker boss) {
        if (!boss.isFighting()) {
            discard();
            return;
        }
        if (returned) {
            head(boss.getBoundingBox().getCenter());
            if (getBoundingBox().inflate(0.3).intersects(boss.getBoundingBox())) {
                boss.stun(STUN_TICKS);
                discard();
                return;
            }
        }
        var path = getBoundingBox();
        setPos(position().add(speed));
        if (!returned) {
            // Desce até o peito e segue rasante: de perto ele não se enterra no piso.
            if (getY() < boss.floor() + 0.3) speed = speed.multiply(1, 0, 1);
            var struck = boss.targets().stream().filter(player -> path.minmax(getBoundingBox()).intersects(player.getBoundingBox())).findFirst();
            struck.ifPresent(player -> boss.strike(level, player, Attack.CUCKOO));
            if (struck.isPresent() || tickCount > LIFE_TICKS || position().subtract(boss.center()).horizontalDistance() > TowerLayout.RADIUS + 1) discard();
        }
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (returned || !(source.getEntity() instanceof Player)) return false;
        returned = true;
        playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 1.4F);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<WakerBird>("fly", 0, test -> test.setAndContinue(FLY))); }
}
