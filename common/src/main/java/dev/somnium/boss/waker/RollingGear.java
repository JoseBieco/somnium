package dev.somnium.boss.waker;

import dev.somnium.registry.SomniumSounds;
import java.util.HashMap;
import java.util.Map;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.waker.WakerRules.Attack;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Uma roda dentada que corre pelo piso e quica no parapeito. Um golpe a manda para onde o jogador olha. */
public class RollingGear extends WakerProp {
    private static final double SPEED = 0.38, EDGE = 11.5;
    private static final int LIFE_TICKS = 140, AGAIN = 20;

    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("roll");

    private final Map<Entity, Integer> struck = new HashMap<>();

    public RollingGear(EntityType<? extends RollingGear> type, Level level) { super(type, level); }

    public static RollingGear roll(ServerLevel level, Waker boss, float yaw) {
        var gear = new RollingGear(SomniumEntities.ROLLING_GEAR, level);
        gear.boss = boss;
        gear.snapTo(boss.getX(), boss.floor(), boss.getZ(), yaw, 0);
        level.addFreshEntity(gear);
        return gear;
    }

    @Override
    protected void act(ServerLevel level, Waker boss) {
        if (tickCount > LIFE_TICKS || !boss.isFighting()) {
            discard();
            return;
        }
        Vec3 way = Vec3.directionFromRotation(0, getYRot()), next = position().add(way.scale(SPEED)), out = next.subtract(boss.center()).multiply(1, 0, 1);
        if (out.length() > EDGE) {
            Vec3 wall = out.normalize();
            if (way.dot(wall) > 0) way = way.subtract(wall.scale(2 * way.dot(wall)));
            setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
            next = boss.center().add(wall.scale(EDGE));
            playSound(SomniumSounds.of("entity.waker.clank"), 1, 0.9F);
        }
        setPos(next.x, boss.floor(), next.z);
        for (var player : boss.targets())
            if (getBoundingBox().intersects(player.getBoundingBox()) && tickCount - struck.getOrDefault(player, -AGAIN) >= AGAIN) {
                struck.put(player, tickCount);
                boss.strike(level, player, Attack.GEARS);
            }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<RollingGear>("roll", 0, test -> test.setAndContinue(ROLL))); }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() == null || source.getEntity() == boss) return false;
        setYRot(source.getEntity().getYRot());
        struck.put(source.getEntity(), tickCount); // quem a rebate não leva dela na mesma hora
        playSound(SomniumSounds.of("entity.waker.clank"), 1, 1.2F);
        return true;
    }
}
