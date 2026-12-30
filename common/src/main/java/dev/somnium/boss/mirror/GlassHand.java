package dev.somnium.boss.mirror;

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

/** A mão que sai do vidro. Só mostra; quem fere é o ataque. */
public class GlassHand extends BossProp<TheDouble> {
    private static final int LIFE_TICKS = 60;
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(GlassHand.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation REACH = RawAnimation.begin().thenPlayAndHold("reach"), GRAB = RawAnimation.begin().thenPlayAndHold("grab");

    public GlassHand(EntityType<? extends GlassHand> type, Level level) { super(type, level); }

    public static GlassHand reach(ServerLevel level, TheDouble boss, Vec3 spot, Vec3 way) {
        var hand = new GlassHand(SomniumEntities.GLASS_HAND, level);
        hand.boss = boss;
        hand.snapTo(spot.x, spot.y, spot.z, (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, 0);
        level.addFreshEntity(hand);
        return hand;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(SHUT, false); }

    public void grab() { entityData.set(SHUT, true); }

    @Override
    protected void act(ServerLevel level, TheDouble boss) { if (tickCount > LIFE_TICKS || !boss.isFighting()) discard(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<GlassHand>("state", 1, test -> test.setAndContinue(entityData.get(SHUT) ? GRAB : REACH))); }
}
