package dev.somnium.boss.watchmaker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.somnium.boss.BossProp;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A pinça que desce do escuro. Só mostra; quem fere é o ataque. */
public class BigPincer extends BossProp<Watchmaker> {
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(BigPincer.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFE_TICKS = 60;
    private static final RawAnimation OPEN = RawAnimation.begin().thenLoop("open"), SNAP = RawAnimation.begin().thenPlayAndHold("snap");

    public BigPincer(EntityType<? extends BigPincer> type, Level level) { super(type, level); }

    public static BigPincer lower(ServerLevel level, Watchmaker boss, Vec3 spot) {
        var pincer = new BigPincer(SomniumEntities.BIG_PINCER, level);
        pincer.boss = boss;
        pincer.setPos(spot);
        level.addFreshEntity(pincer);
        return pincer;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(SHUT, false); }

    public void snap() { entityData.set(SHUT, true); }

    @Override
    protected void act(ServerLevel level, Watchmaker boss) { if (tickCount > LIFE_TICKS) discard(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<BigPincer>("state", 2, test -> test.setAndContinue(entityData.get(SHUT) ? SNAP : OPEN))); }
}
