package dev.somnium.boss.sandman;

import java.util.List;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** O pátio do castelo, 31 por 31, a partir da Ampulheta, que fica em pé no meio do piso. As medidas são as de {@code docs/ferramentas/castelo.py}. */
public final class CourtLayout {
    public static final double HALF = 15.5, BOSS_HALF = 13.5;
    private static final double HEADROOM = 14;
    /** A quantos blocos da Ampulheta fica o baldinho, do lado contrário ao portão. */
    public static final int PAIL = 14;
    private static final int BEHIND = 4, F = SandmanRules.FOUNTAIN;
    /** As bacias ficam um bloco acima da borda de cada fonte. */
    private static final List<Vec3i> FOUNTAINS = List.of(new Vec3i(-F, 1, -F), new Vec3i(F, 1, -F), new Vec3i(-F, 1, F), new Vec3i(F, 1, F));

    private CourtLayout() {}

    public static Vec3 center(BlockPos hub) { return Vec3.atBottomCenterOf(hub); }

    /** Onde ele dorme em pé: atrás da Ampulheta, para quem entra pelo portão. */
    public static Vec3 bed(BlockPos hub, Direction gate) { return center(hub).relative(gate.getOpposite(), BEHIND); }

    /** O fundo do atalho do castelo, embaixo do terraço do portão. */
    public static BlockPos shaft(BlockPos hub, Direction gate) { return hub.relative(gate, 19).relative(gate.getClockWise(), 11).below(13); }

    public static List<BlockPos> fountains(BlockPos hub) { return FOUNTAINS.stream().map(hub::offset).toList(); }

    /** Onde pode estar a Ampulheta de quem achou esta bacia. */
    public static List<BlockPos> hubs(BlockPos fountain) { return FOUNTAINS.stream().map(fountain::subtract).toList(); }

    public static boolean isInside(BlockPos hub, Vec3 pos) {
        Vec3 way = pos.subtract(center(hub));
        return Math.abs(way.x) <= HALF && Math.abs(way.z) <= HALF && way.y > -0.6 && way.y < HEADROOM;
    }

    /** O ponto do piso mais próximo deste em que cabe o chefe. */
    public static Vec3 clamp(BlockPos hub, Vec3 pos) {
        Vec3 center = center(hub);
        return new Vec3(Math.clamp(pos.x, center.x - BOSS_HALF, center.x + BOSS_HALF), center.y, Math.clamp(pos.z, center.z - BOSS_HALF, center.z + BOSS_HALF));
    }

    /** Se há, perto deste ponto, onde subir para escapar da Maré: a Ampulheta, a borda de uma fonte ou uma torre de areia. */
    public static boolean hasHighGround(ServerLevel level, BlockPos hub, Vec3 from) {
        if (near(center(hub), from)) return true;
        for (BlockPos fountain : fountains(hub)) for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos rim = fountain.below().relative(side);
            if (near(Vec3.atBottomCenterOf(rim), from) && level.getBlockState(rim).isSolidRender() && level.getBlockState(rim.above()).getCollisionShape(level, rim.above()).isEmpty()) return true;
        }
        int reach = Mth.floor(SandmanRules.HIGH_REACH);
        BlockPos middle = BlockPos.containing(from.x, hub.getY(), from.z);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach))) if (level.getBlockState(pos).is(SomniumBlocks.SAND_SPIRE) && near(Vec3.atBottomCenterOf(pos), from)) return true;
        return false;
    }

    private static boolean near(Vec3 spot, Vec3 from) { return spot.subtract(from).horizontalDistance() <= SandmanRules.HIGH_REACH; }
}
