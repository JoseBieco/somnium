package dev.somnium.boss.attack;

import java.util.List;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.WeaverAttack;
import net.minecraft.world.phys.Vec3;

/** Duas esferas que seguram flechas: uma no alvo, outra do lado oposto do mostrador. */
public final class Pockets implements WeaverAttack {
    @Override
    public void warn(NightmareWeaver boss, int tick) { boss.show(NightmareWeaver.Act.SPREAD); }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        var target = boss.pickTarget();
        if (target == null) return false;
        Vec3 here = target.getBoundingBox().getCenter(), middle = WeaverArena.above(boss.center(), 1);
        boss.thicken(List.of(here, new Vec3(2 * middle.x - here.x, middle.y, 2 * middle.z - here.z)));
        return false;
    }
}
