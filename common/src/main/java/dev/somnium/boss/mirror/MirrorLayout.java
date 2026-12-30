package dev.somnium.boss.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * A sala do espelho, 25 ao longo da moldura por 13 de cada lado dela, a partir do fecho da moldura, no meio dela e no piso.
 * {@code front} aponta para o lado da porta. As medidas são as de {@code docs/ferramentas/casa_do_lago.py}.
 */
public record MirrorLayout(BlockPos hub, Direction front) {
    public static final int HALF = 12, DEPTH = 13;
    private static final double WIDE = HALF + 0.5, DEEP = DEPTH + 0.5, HEADROOM = 8, BODY = 0.8, THRESHOLD = 1.2;

    public Vec3 center() { return Vec3.atBottomCenterOf(hub); }

    /** O ponto a {@code along} do meio da moldura e a {@code across} dela; positivo é o lado da porta. */
    public Vec3 at(double along, double across) { return center().relative(front, across).relative(front.getClockWise(), along); }

    public double across(Vec3 pos) { return pos.subtract(center()).dot(Vec3.atLowerCornerOf(front.getUnitVec3i())); }

    public double along(Vec3 pos) { return pos.subtract(center()).dot(Vec3.atLowerCornerOf(front.getClockWise().getUnitVec3i())); }

    /** De que lado da moldura: 1 é o da porta, -1 o outro. */
    public int side(Vec3 pos) { return across(pos) >= 0 ? 1 : -1; }

    /** O mesmo ponto do outro lado do vidro. */
    public Vec3 mirror(Vec3 pos) { return pos.relative(front, -2 * across(pos)); }

    public Vec3 mirrorWay(Vec3 way) { return way.relative(front, -2 * way.dot(Vec3.atLowerCornerOf(front.getUnitVec3i()))); }

    public float mirrorYaw(float yaw) { return front.getAxis() == Direction.Axis.Z ? 180 - yaw : -yaw; }

    public boolean isInside(Vec3 pos) { return Math.abs(across(pos)) <= DEEP && Math.abs(along(pos)) <= WIDE && pos.y - hub.getY() > -0.6 && pos.y - hub.getY() < HEADROOM; }

    /** O ponto do piso, deste lado da moldura, mais próximo deste em que ele cabe. */
    public Vec3 clamp(Vec3 pos, int side) { return at(Math.clamp(along(pos), BODY - WIDE, WIDE - BODY), side * Math.clamp(side * across(pos), THRESHOLD, DEEP - BODY)); }
}
