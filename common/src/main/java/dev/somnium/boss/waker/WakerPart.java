package dev.somnium.boss.waker;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Um sino ou a chave: não se vê, mas é o que diz onde o golpe acertou. */
public class WakerPart extends WakerProp {
    /** Para o lado, para a frente e para cima, com ele em pé e agachado. */
    public enum Kind {
        LEFT_BELL(-0.95, 0, 3.4, 2.2), RIGHT_BELL(0.95, 0, 3.4, 2.2), KEY(0, -1.2, 2.1, 0.9);

        private final double side, front, high, low;

        Kind(double side, double front, double high, double low) {
            this.side = side;
            this.front = front;
            this.high = high;
            this.low = low;
        }

        public boolean isBell() { return this != KEY; }

        Vec3 at(Waker boss) {
            Vec3 ahead = Vec3.directionFromRotation(0, boss.getYRot());
            return boss.position().add(ahead.scale(front)).add(-ahead.z * side, boss.isLow() ? low : high, ahead.x * side);
        }
    }

    private static final EntityDataAccessor<Boolean> RINGING = SynchedEntityData.defineId(WakerPart.class, EntityDataSerializers.BOOLEAN);

    private Kind kind = Kind.KEY;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(RINGING, false);
    }

    /** Se é um sino que ainda falta calar neste Toque. */
    public boolean isRinging() { return entityData.get(RINGING); }


    public WakerPart(EntityType<? extends WakerPart> type, Level level) { super(type, level); }

    static WakerPart of(ServerLevel level, Waker boss, Kind kind) {
        var part = new WakerPart(SomniumEntities.WAKER_PART, level);
        part.boss = boss;
        part.kind = kind;
        part.setPos(kind.at(boss));
        level.addFreshEntity(part);
        return part;
    }

    public Kind kind() { return kind; }

    @Override
    protected void act(ServerLevel level, Waker boss) {
        setPos(kind.at(boss));
        entityData.set(RINGING, boss.isStillRinging(kind));
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return boss != null && boss.hurtPart(level, source, damage, kind); }
}
