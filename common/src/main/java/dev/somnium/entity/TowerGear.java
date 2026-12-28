package dev.somnium.entity;

import com.geckolib.animatable.manager.AnimatableManager;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Uma engrenagem da Casa de máquinas: só imagem, como as pás do Moinho. A posição é o eixo; o ângulo sai da hora do mundo. */
public class TowerGear extends WindmillSails {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TowerGear.class, EntityDataSerializers.FLOAT);
    /** Graus por tick; negativo gira para o outro lado. As que se encostam giram ao contrário, a menor mais depressa. */
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(TowerGear.class, EntityDataSerializers.FLOAT);

    public TowerGear(EntityType<? extends TowerGear> type, Level level) { super(type, level); }

    /** Quantas vezes maior que a engrenagem que rola na luta. */
    public float size() { return entityData.get(SIZE); }

    public float angle(float partialTick) { return (float) ((level().getGameTime() + (double) partialTick) * entityData.get(SPEED) % 360); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1F);
        builder.define(SPEED, 1F);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        entityData.set(SIZE, input.getFloatOr("size", 1));
        entityData.set(SPEED, input.getFloatOr("speed", 1));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("size", size());
        output.putFloat("speed", entityData.get(SPEED));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
