package dev.somnium.boss.bogeyman.attack;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.RoomLayout;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;

/** O Esconde-esconde: todos os esconderijos mostram botões acesos, e só um é ele. Os dele têm tamanhos diferentes. */
public final class Seek implements BogeymanAttack {
    private static final int FLICKERS = 4, FLICKER_TICKS = 3, COUNT_TICKS = 30;

    private final Lunge lunge = new Lunge(Attack.SEEK);

    @Override
    public void warn(Bogeyman boss, int tick) {
        if (tick % FLICKER_TICKS == 0 && tick < FLICKERS * FLICKER_TICKS) {
            shades(boss, tick % (2 * FLICKER_TICKS) != 0);
            boss.playSound(dev.somnium.registry.SomniumSounds.of("block.giant_lamp.snuff"), 2, 1.4F);
        }
        if (tick != FLICKERS * FLICKER_TICKS) return;
        for (Hideout hideout : boss.open()) hideout.show(hideout == boss.inside() ? Hideout.Mood.PEEK : Hideout.Mood.FAKE);
        boss.playSound(Bogeyman.sound("giggle"), 3, 1);
    }

    /** Só a cúpula pisca: a luz no chão e a Coragem não mudam. */
    private static void shades(Bogeyman boss, boolean lit) {
        if (boss.box() == null || !(boss.level() instanceof ServerLevel level)) return;
        for (Vec3i lamp : RoomLayout.LAMPS) GiantLampBlock.flicker(level, boss.box().at(lamp), lit);
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (tick == 0) clear(boss);
        if (tick >= COUNT_TICKS) return lunge.run(boss, tick - COUNT_TICKS);
        lunge.warn(boss, tick);
        return true;
    }

    private static void clear(Bogeyman boss) {
        for (Hideout hideout : boss.open()) if (hideout.mood() == Hideout.Mood.FAKE) hideout.show(Hideout.Mood.CALM);
    }

    @Override
    public void stop(Bogeyman boss) {
        clear(boss);
        shades(boss, true);
    }
}
