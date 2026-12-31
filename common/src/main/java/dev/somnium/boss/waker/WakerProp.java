package dev.somnium.boss.waker;

import dev.somnium.boss.BossProp;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Uma peça da luta com o Despertador. */
public abstract class WakerProp extends BossProp<Waker> {
    protected WakerProp(EntityType<? extends WakerProp> type, Level level) { super(type, level); }
}
