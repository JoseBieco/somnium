package dev.somnium.boss.attack;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverAttack;
import net.minecraft.server.level.ServerLevel;

/** Duas linhas cruzadas sob o jogador. Elas avisam e ferem por conta própria. */
public final class Web implements WeaverAttack {
    @Override
    public void warn(NightmareWeaver boss, int tick) {
        boss.show(NightmareWeaver.Act.SPREAD);
        var target = tick == 0 ? boss.pickTarget() : null;
        if (target != null && boss.level() instanceof ServerLevel level) TemporalWeb.weave(level, boss, target.position());
    }

    @Override
    public boolean run(NightmareWeaver boss, int tick) { return false; }
}
