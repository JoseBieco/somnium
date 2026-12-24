package dev.somnium.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;

/** O jogo gira o corpo parado atrás da cabeça; o de quem está preso no lugar só segue a entidade. */
class FixedBody extends BodyRotationControl {
    private final Mob mob;

    FixedBody(Mob mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public void clientTick() { mob.setYBodyRot(mob.getYRot()); }
}
