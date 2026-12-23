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
    /** Nada que o chefe faz o leva para mais longe que isto, para ele nunca pairar sobre o vazio. */
    public static final double INNER = 16;

    private WeaverArena() {}

    public static double distance(BlockPos center, Vec3 pos) { return Math.hypot(pos.x - center.getX() - 0.5, pos.z - center.getZ() - 0.5); }

    /** Um ponto a {@code up} blocos do piso. */
    public static Vec3 above(BlockPos center, double up) { return Vec3.atBottomCenterOf(center).add(0, 1 + up, 0); }

    public static List<ServerPlayer> players(ServerLevel level, BlockPos center, double radius) {
        return level.getPlayers(player -> player.isAlive() && !player.isSpectator() && isWithin(center, player, radius));
    }

    public static boolean isWithin(BlockPos center, Entity entity, double radius) { return distance(center, entity.position()) <= radius; }
}
