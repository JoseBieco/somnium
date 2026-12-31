package dev.somnium.boss.watchmaker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Uma mola armada no piso: fere e lança quem pisa, alto o bastante para passar por cima do pêndulo. */
public class FloorSpring extends BossProp<Watchmaker> {
    static final double REACH = 0.9;
    private static final double LAUNCH = 1.05, LOW = 0.6;
    private static final int LIFE_TICKS = 160, SPRUNG_TICKS = 14, SOFT_TICKS = 50;
    private static final EntityDataAccessor<Boolean> SPRUNG = SynchedEntityData.defineId(FloorSpring.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SET = RawAnimation.begin().thenLoop("set"), JUMP = RawAnimation.begin().thenPlayAndHold("jump");

    private int left = LIFE_TICKS;
    private boolean echo;

    public FloorSpring(EntityType<? extends FloorSpring> type, Level level) { super(type, level); }

    public static void set(ServerLevel level, Watchmaker boss, Vec3 spot) {
        var spring = new FloorSpring(SomniumEntities.FLOOR_SPRING, level);
        spring.boss = boss;
        spring.echo = boss.isEchoing();
        spring.setPos(spot);
        level.addFreshEntity(spring);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(SPRUNG, false); }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) {
        if (--left <= 0 || !boss.isFighting()) {
            discard();
            return;
        }
        if (entityData.get(SPRUNG)) return;
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(position());
            if (way.horizontalDistance() > REACH || way.y > LOW) continue;
            boss.strike(level, player, Attack.SPRINGS, echo);
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1).add(0, LAUNCH, 0));
            player.syncVelocity = true;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_TICKS, 0, false, false, false)); // a queda não fere de novo
            playSound(SomniumSounds.of("entity.watchmaker.boing"), 1.5F, 1);
            entityData.set(SPRUNG, true);
            left = SPRUNG_TICKS;
            return;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<FloorSpring>("state", 0, test -> test.setAndContinue(entityData.get(SPRUNG) ? JUMP : SET))); }
}
