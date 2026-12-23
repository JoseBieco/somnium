package dev.somnium.boss;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Distâncias da luta, sempre na horizontal e a partir do bloco do meio do piso. */
public final class WeaverArena {
    /** Até onde a luta vale: raio do mostrador com as ilhas. */
    public static final double REACH = 28;
    /** Até onde a presença de alguém mantém a luta viva. */
    public static final double PRESENCE = 48;
    /** O chefe não paira mais longe que isto, para nunca parar sobre o vazio. */
    public static final double INNER = 16;

    private WeaverArena() {}

    public static double distance(BlockPos center, Vec3 pos) { return Math.hypot(pos.x - center.getX() - 0.5, pos.z - center.getZ() - 0.5); }

    /** Um ponto a {@code up} blocos do piso. */
    public static Vec3 above(BlockPos center, double up) { return Vec3.atBottomCenterOf(center).add(0, 1 + up, 0); }

    /** O mesmo ponto, trazido para até {@code radius} do centro, na mesma altura. */
    public static Vec3 pull(BlockPos center, Vec3 spot, double radius) {
        double away = distance(center, spot);
        if (away <= radius) return spot;
        Vec3 middle = Vec3.atBottomCenterOf(center);
        return new Vec3(middle.x + (spot.x - middle.x) * radius / away, spot.y, middle.z + (spot.z - middle.z) * radius / away);
    }

    public static List<ServerPlayer> players(ServerLevel level, BlockPos center, double radius) {
        return level.getPlayers(player -> player.isAlive() && !player.isSpectator() && isWithin(center, player, radius));
    }

    public static boolean isWithin(BlockPos center, Entity entity, double radius) { return distance(center, entity.position()) <= radius; }
}
