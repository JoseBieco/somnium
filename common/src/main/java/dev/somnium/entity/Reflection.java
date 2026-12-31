package dev.somnium.entity;

import dev.somnium.item.DreamHourglass;
import dev.somnium.item.PocketMirror;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;

/** O que o Espelho de Bolso deixa: fica parado no lugar de quem o usou, e os monstros vão atrás dele. Chefes não se enganam. */
public class Reflection extends PlayerImage {
    private static final int LOOK_TICKS = 5;
    private static final double REACH = 24;

    public Reflection(ServerPlayer owner) {
        super(owner);
        snapTo(owner.position(), owner.getYRot(), owner.getXRot());
        yBodyRot = yHeadRot = owner.getYRot();
        if (owner.isShiftKeyDown()) setPose(Pose.CROUCHING);
    }

    // shortcut: criaturas que escolhem o alvo pela memória, como o Piglin e o Warden, ignoram setTarget; ver BrainUtil se um dia fizerem falta.
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) return;
        super.tick();
        if (tickCount >= PocketMirror.LAST_TICKS || !isOwnerHere()) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 24, 0.3, 0.6, 0.3, 0.04);
            discard();
        } else if (tickCount % LOOK_TICKS == 1) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(REACH), mob -> mob instanceof Enemy && mob.getTarget() == owner && !mob.is(DreamHourglass.BOSSES))) mob.setTarget(this);
        }
    }
}
