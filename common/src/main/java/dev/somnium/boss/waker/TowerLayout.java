package dev.somnium.boss.waker;

import dev.somnium.boss.bogeyman.RoomLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;

/** Onde fica cada coisa da Torre, a partir do miolo do mostrador do mirante. As medidas são as de {@code docs/ferramentas/torre.py}. */
public final class TowerLayout {
    /** O piso onde se luta, por dentro do parapeito; e até onde o chefe vai. */
    public static final double RADIUS = 12.4, BOSS_RADIUS = 10.5;
    private static final int GROUND = -50, HEADROOM = 14;
    /** A cabeceira da Cama da Relojoaria. */
    public static final Vec3i BED = new Vec3i(-10, GROUND + 1, -2);
    /** O fundo do torreão. */
    public static final Vec3i SHAFT = new Vec3i(0, GROUND, -15);

    /** O baú do mirante, no parapeito do lado da porta. */
    public static final Vec3i CHEST = new Vec3i(0, 1, 13);

    private TowerLayout() {}

    public static BlockPos at(BlockPos hub, Direction facing, Vec3i offset) { return RoomLayout.at(hub, facing, offset); }

    /** Em pé no meio do piso. */
    public static Vec3 center(BlockPos hub) { return Vec3.atBottomCenterOf(hub.above()); }

    public static boolean isInside(BlockPos hub, Vec3 pos) {
        Vec3 way = pos.subtract(center(hub));
        return way.horizontalDistance() <= RADIUS + 0.5 && way.y > -0.6 && way.y < HEADROOM;
    }

    /** O ponto mais próximo deste, a até {@code radius} do meio. */
    public static Vec3 clamp(BlockPos hub, Vec3 pos, double radius) {
        Vec3 center = center(hub), way = pos.subtract(center).multiply(1, 0, 1);
        return way.length() <= radius ? pos : center.add(way.normalize().scale(radius)).add(0, pos.y - center.y, 0);
    }
}
