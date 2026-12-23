package dev.somnium.boss.attack;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAttack;

/** O aviso é a divisão. Depois dele a luta segue, com as cópias em volta. */
public final class Clones implements WeaverAttack {
    @Override
    public void warn(NightmareWeaver boss, int tick) { boss.show(NightmareWeaver.Act.SPREAD); }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        boss.split();
        return false;
    }
}
