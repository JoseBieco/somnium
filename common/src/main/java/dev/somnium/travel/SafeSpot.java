package dev.somnium.travel;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.phys.Vec3;

public final class SafeSpot {
    private SafeSpot() {}

    /** Lugar para um jogador em pé, a até 1 bloco de {@code center}. Prefere o chão ao lado a subir no próprio bloco. */
    public static Optional<Vec3> near(ServerLevel level, BlockPos center) {
        return BlockPos.betweenClosedStream(center.offset(-1, -1, -1), center.offset(1, 1, 1))
            .map(BlockPos::immutable)
            .sorted(Comparator.<BlockPos, Boolean>comparing(pos -> !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                .thenComparing(pos -> cost(pos.subtract(center))))
            .map(pos -> DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, pos, true))
            .filter(Objects::nonNull)
            .findFirst();
    }

    private static int cost(BlockPos offset) {
        return offset.getX() * offset.getX() + offset.getZ() * offset.getZ() + 3 * offset.getY() * offset.getY();
    }
}
