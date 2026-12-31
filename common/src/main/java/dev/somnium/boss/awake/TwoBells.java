package dev.somnium.boss.awake;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.somnium.boss.AwakenedRules;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Do Despertador: dois sinos descem e tocam. Calar os dois o deixa tonto; se um ainda toca na hora, todos se ferem. */
public final class TwoBells implements Borrowed {
    private static final double APART = 8, HIGH = 12;

    private final List<BorrowedPiece> bells = new ArrayList<>();
    /** Quem estava aqui quando os sinos pousaram: um passo para fora no fim não livra. */
    private final Set<ServerPlayer> heard = new HashSet<>();
    private boolean over;

    @Override
    public void tick(NightmareWeaver boss, ServerLevel level, int tick) {
        if (over) return;
        if (tick == 0) for (int side = -1; side <= 1; side += 2) bells.add(BorrowedPiece.raise(SomniumEntities.WEAVER_BELL, level, boss, WeaverArena.above(boss.center(), HIGH).add(side * APART, 0, 0)));
        if (tick < AwakenedRules.BELLS_DOWN) for (BorrowedPiece bell : bells) bell.setPos(bell.getX(), WeaverArena.above(boss.center(), HIGH * (1 - (tick + 1.0) / AwakenedRules.BELLS_DOWN)).y, bell.getZ());
        if (tick == AwakenedRules.BELLS_DOWN) heard.addAll(boss.inside());
        int left = AwakenedRules.TOLL - tick;
        if (tick % (left > 60 ? 10 : left > 25 ? 5 : 2) == 0) for (BorrowedPiece bell : bells) if (!bell.isBroken()) {
            bell.playSound(SomniumSounds.of("entity.waker.ring"), 2, 1.2F - left * 0.003F);
            level.sendParticles(ParticleTypes.NOTE, true, true, bell.getX(), bell.getY() + 2.4, bell.getZ(), 1, 0.4, 0.2, 0.4, 1);
        }
        if (left > 0) return;
        heard.retainAll(WeaverArena.players(level, boss.center(), WeaverArena.PRESENCE));
        heard.addAll(boss.inside());
        for (ServerPlayer player : heard) player.hurtServer(level, level.damageSources().indirectMagic(boss, boss), AwakenedRules.TOLL_DAMAGE);
        Vec3 middle = WeaverArena.above(boss.center(), 1);
        level.sendParticles(ParticleTypes.SONIC_BOOM, true, true, middle.x, middle.y + 1, middle.z, 6, 5, 0.5, 5, 0);
        boss.playSound(SomniumSounds.of("entity.waker.alarm"), 4, 1);
        stop(boss, level);
    }

    @Override
    public void broke(NightmareWeaver boss, ServerLevel level) {
        if (over || !bells.stream().allMatch(BorrowedPiece::isBroken)) return;
        stop(boss, level);
        boss.open(AwakenedRules.SILENCED_TICKS, WeaverArena.above(boss.center(), 1), false);
    }

    @Override
    public void stop(NightmareWeaver boss, ServerLevel level) {
        over = true;
        for (BorrowedPiece bell : bells) bell.vanish(level);
    }
}
