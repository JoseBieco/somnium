package dev.somnium.sound;

import dev.somnium.entity.CloudAllay;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O que acontece com as criaturas quando qualquer sino toca. */
public final class BellEffects {
    public enum Source { BELL, HAND_BELL, NOTE_BLOCK }

    private static final double RADIUS = 16;

    private BellEffects() {}

    public static void ring(ServerLevel level, Vec3 pos, Source source) {
        for (CloudAllay allay : level.getEntitiesOfClass(CloudAllay.class, AABB.ofSize(pos, RADIUS * 2 + 2, RADIUS * 2 + 2, RADIUS * 2 + 2), a -> a.distanceToSqr(pos) <= RADIUS * RADIUS)) allay.hearBell(level);
    }
}
