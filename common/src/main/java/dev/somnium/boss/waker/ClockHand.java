package dev.somnium.boss.waker;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Um ponteiro no piso. Quem o gira e decide quem ele acerta é o ataque. */
public class ClockHand extends WakerProp {
    public static final double SHORT = 7, LONG = 12.4, TALL = 2.5;
    private static final EntityDataAccessor<Boolean> LONG_ONE = SynchedEntityData.defineId(ClockHand.class, EntityDataSerializers.BOOLEAN);

    public ClockHand(EntityType<? extends ClockHand> type, Level level) { super(type, level); }

    /** @param angle em graus, do leste para o sul */
    public static ClockHand lay(ServerLevel level, Waker boss, boolean isLong, float angle) {
        var hand = new ClockHand(SomniumEntities.CLOCK_HAND, level);
        hand.boss = boss;
        hand.entityData.set(LONG_ONE, isLong);
        hand.setPos(boss.center());
        hand.turn(angle);
        hand.yRotO = hand.getYRot();
        level.addFreshEntity(hand);
        return hand;
    }

    public boolean isLong() { return entityData.get(LONG_ONE); }

    public void turn(float angle) { setYRot(angle - 90); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(LONG_ONE, false); }
}
