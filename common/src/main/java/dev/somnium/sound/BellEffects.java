package dev.somnium.sound;

import java.util.List;

import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.DistortedVex;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O que acontece com as criaturas quando qualquer sino toca. */
public final class BellEffects {
    public enum Source { BELL, HAND_BELL, NOTE_BLOCK }

    private static final double RADIUS = 16;
    private static final int REVEAL_TICKS = 200;

    private BellEffects() {}

    public static void ring(ServerLevel level, Vec3 pos, Source source) {
        for (CloudAllay allay : near(level, pos, CloudAllay.class)) allay.hearBell(level);
        if (source == Source.NOTE_BLOCK) return;
        for (CrawlingPhantom phantom : near(level, pos, CrawlingPhantom.class)) phantom.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS));
        for (DistortedVex vex : near(level, pos, DistortedVex.class)) vex.stun(level, DistortedVex.STUN_TICKS);
    }

    private static <T extends Entity> List<T> near(ServerLevel level, Vec3 pos, Class<T> type) {
        return level.getEntitiesOfClass(type, AABB.ofSize(pos, RADIUS * 2 + 2, RADIUS * 2 + 2, RADIUS * 2 + 2), entity -> entity.distanceToSqr(pos) <= RADIUS * RADIUS);
    }
}
