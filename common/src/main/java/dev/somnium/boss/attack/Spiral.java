package dev.somnium.boss.attack;

import dev.somnium.boss.FightRules;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.WeaverAttack;
import dev.somnium.boss.WeaverSounds;
import net.minecraft.world.phys.Vec3;

/** Três mergulhos seguidos, cada um com o seu aviso, e depois a queda, exausto, sobre o altar. */
public final class Spiral implements WeaverAttack {
    private static final int DIVES = 3, PAUSE_TICKS = 20, EXHAUSTED_TICKS = 90;
    private static final double FALL_SPEED = 1.2;

    private Dive dive = new Dive(false);
    private int done, clock;
    private boolean diving = true;

    @Override
    public boolean steers() { return true; }

    @Override
    public void warn(NightmareWeaver boss, int tick) { dive.warn(boss, tick); }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        if (done == DIVES) return fall(boss);
        if (diving) {
            if (dive.run(boss, 0)) return true;
            diving = false;
            clock = 0;
            done++;
            return true;
        }
        int warning = ++clock - PAUSE_TICKS;
        if (warning < 0) {
            boss.show(NightmareWeaver.Act.FLY);
            boss.climb(); // de perto, o próximo mergulho não teria como ser visto
            return true;
        }
        if (warning == 0) {
            dive = new Dive(false);
            boss.playSound(WeaverSounds.WARNING.get(Attack.DIVE), WeaverSounds.ARENA, 1);
        }
        dive.warn(boss, warning);
        diving = warning == FightRules.warning(Attack.DIVE) - 1;
        return true;
    }

    private static boolean fall(NightmareWeaver boss) {
        Vec3 altar = WeaverArena.above(boss.center(), 1);
        if (boss.position().distanceToSqr(altar) > 0.01) {
            boss.show(NightmareWeaver.Act.EXHAUSTED);
            boss.flyTo(altar, FALL_SPEED);
            return true;
        }
        boss.open(EXHAUSTED_TICKS, altar, true);
        return false;
    }
}
