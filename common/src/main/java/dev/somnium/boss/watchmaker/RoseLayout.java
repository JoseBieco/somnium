package dev.somnium.boss.watchmaker;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** A rosácea, 27 por 27, a partir do relógio de bolso, que fica no banquinho do meio. As medidas são as de {@code docs/ferramentas/catedral.py}. */
public final class RoseLayout {
    public static final int HALF = 13;
    public static final double INSIDE = 13.5, BOSS_HALF = 11.5, FLOOR = 13.2;
    /** Do piso ao eixo do pêndulo quando ele está recolhido, e quanto ele desce para varrer o piso. */
    public static final double PIVOT = 25, DROP = 10;
    /** Do relógio à gaveta do prêmio, no lado oposto ao da chegada. */
    public static final int DRAWER = 14;
    private static final double HEADROOM = 16;
    private static final int BEHIND = 3, GEAR = 8, GEAR_FRONT = 4, GEAR_SIDE = 7;

    private RoseLayout() {}

    public static Vec3 center(BlockPos hub) { return Vec3.atBottomCenterOf(hub); }

    /** Onde ele trabalha: atrás do relógio, para quem chega pela frente. */
    public static Vec3 bench(BlockPos hub, Direction front) { return center(hub).relative(front.getOpposite(), BEHIND); }

    /** O pé do atalho da Catedral, na nave: ao lado do patamar do portão, 35 abaixo do relógio. */
    public static BlockPos shaft(BlockPos hub, Direction front) { return hub.relative(front, 18).relative(front.getCounterClockWise(), 7).below(35); }

    /** As três engrenagens-mestras: uma no fundo e duas mais à frente, a uns 8 blocos do meio. */
    public static List<Vec3> gears(BlockPos hub, Direction front) {
        Vec3 near = center(hub).relative(front, GEAR_FRONT);
        return List.of(center(hub).relative(front.getOpposite(), GEAR), near.relative(front.getClockWise(), GEAR_SIDE), near.relative(front.getCounterClockWise(), GEAR_SIDE));
    }

    public static boolean isInside(BlockPos hub, Vec3 pos) {
        Vec3 way = pos.subtract(center(hub));
        return Math.abs(way.x) <= INSIDE && Math.abs(way.z) <= INSIDE && way.y > -0.6 && way.y < HEADROOM;
    }

    /** O ponto do piso mais próximo deste em que cabe o chefe. */
    public static Vec3 clamp(BlockPos hub, Vec3 pos) { return clamp(hub, pos, BOSS_HALF); }

    /** O ponto do piso mais próximo deste, até o pé da mureta: onde alguém pode estar, e portanto onde um golpe pode cair. */
    public static Vec3 onFloor(BlockPos hub, Vec3 pos) { return clamp(hub, pos, FLOOR); }

    private static Vec3 clamp(BlockPos hub, Vec3 pos, double half) {
        Vec3 center = center(hub);
        return new Vec3(Math.clamp(pos.x, center.x - half, center.x + half), center.y, Math.clamp(pos.z, center.z - half, center.z + half));
    }
}
