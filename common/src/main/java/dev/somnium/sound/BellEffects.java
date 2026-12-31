package dev.somnium.sound;

import java.util.List;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.DistortedVex;
import dev.somnium.registry.SomniumTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O que acontece com as criaturas quando qualquer sino toca. */
public final class BellEffects {
    public enum Source { BELL, HAND_BELL, NOTE_BLOCK }

    private static final double RADIUS = 16;
    /** Da beira do mostrador ao mais próximo dos três, contando a altura do voo. */
    private static final double WEAVER_RADIUS = 18;
    private static final double RAM_RADIUS = 64;
    private static final int REVEAL_TICKS = 200;

    private BellEffects() {}

    public static void ring(ServerLevel level, Vec3 pos, Source source) { ring(level, pos, source, null); }

    /** @param ringer quem tocou o Sino de Mão, para as conquistas */
    public static void ring(ServerLevel level, Vec3 pos, Source source, @Nullable ServerPlayer ringer) {
        for (CloudAllay allay : near(level, pos, CloudAllay.class)) if (allay.hearBell(level) && ringer != null) SomniumTriggers.BELL_UPDRAFT.trigger(ringer);
        near(level, pos, dev.somnium.boss.sandman.Sandman.class, WEAVER_RADIUS).forEach(dev.somnium.boss.sandman.Sandman::hearBell);
        near(level, pos, dev.somnium.boss.watchmaker.Watchmaker.class, WEAVER_RADIUS).forEach(boss -> { if (boss.isFighting()) boss.hear(pos); });
        if (source == Source.NOTE_BLOCK) return;
        for (CrawlingPhantom phantom : near(level, pos, CrawlingPhantom.class)) phantom.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS));
        for (DistortedVex vex : near(level, pos, DistortedVex.class)) vex.stun(level, DistortedVex.STUN_TICKS);
        if (source == Source.HAND_BELL) near(level, pos, dev.somnium.boss.waker.Waker.class, WEAVER_RADIUS).forEach(dev.somnium.boss.waker.Waker::hearHandBell);
        if (ringer != null) near(level, pos, dev.somnium.entity.MistRam.class, RAM_RADIUS).forEach(ram -> ram.hearOwner(level, ringer));
        if (source == Source.HAND_BELL) near(level, pos, NightmareWeaver.class, WEAVER_RADIUS).stream().findFirst().ifPresent(weaver -> {
            if (weaver.hearHandBell(level) && ringer != null) SomniumTriggers.BELL_CLONES.trigger(ringer);
        });
    }

    private static <T extends Entity> List<T> near(ServerLevel level, Vec3 pos, Class<T> type) { return near(level, pos, type, RADIUS); }

    private static <T extends Entity> List<T> near(ServerLevel level, Vec3 pos, Class<T> type, double radius) {
        return level.getEntitiesOfClass(type, AABB.ofSize(pos, radius * 2 + 2, radius * 2 + 2, radius * 2 + 2), entity -> entity.distanceToSqr(pos) <= radius * radius);
    }
}
