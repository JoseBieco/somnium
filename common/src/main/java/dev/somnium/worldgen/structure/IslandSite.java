package dev.somnium.worldgen.structure;

import java.util.Arrays;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Procura chão para uma estrutura: o ponto sorteado e os 8 vizinhos. Entre as ilhas só há vazio, e o jogo não confere isso. */
public final class IslandSite {
    /** A Clareira, construída depois, limparia o que estivesse mais perto que isto. */
    public static final int CENTER_GAP = 64;
    static final int LOWEST_LAND = 64;
    private static final int STEP = 16, THINNEST = 4, THICKEST = 40;
    private static final int[][] OFFSETS = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
    /** Cantos e centro primeiro: reprovam a maioria dos lugares ruins com 5 colunas em vez de 25. */
    private static final int[] ORDER = {0, 4, 20, 24, 12, 2, 10, 14, 22, 1, 3, 5, 6, 7, 8, 9, 11, 13, 15, 16, 17, 18, 19, 21, 23};

    private IslandSite() {}

    /** {@code floor} é o bloco do piso, no centro. {@code door} leva o lado sul do modelo para o lado mais fácil de entrar. */
    public record Ground(BlockPos floor, Rotation door) {}

    /** {@code surface} é o bloco de cima da ilha no centro; {@code underside}, o primeiro Y livre abaixo dela. */
    public record Hanging(BlockPos surface, int underside) {}

    public static Optional<Ground> find(Structure.GenerationContext context, int footprint, int maxDrop) {
        for (int[] offset : OFFSETS) {
            int x = context.chunkPos().getMiddleBlockX() + offset[0] * STEP, z = context.chunkPos().getMiddleBlockZ() + offset[1] * STEP;
            if (!allowed(context, x, z, footprint)) continue;
            int[] heights = new int[25];
            int min = Integer.MAX_VALUE, max = 0;
            for (int cell : ORDER) {
                int y = heights[cell] = top(context, x + along(cell % 5, footprint), z + along(cell / 5, footprint));
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (min <= LOWEST_LAND || max - min > maxDrop) break;
            }
            if (min <= LOWEST_LAND || max - min > maxDrop) continue;
            int[] sorted = heights.clone();
            Arrays.sort(sorted);
            int floor = sorted[12];
            return Optional.of(new Ground(new BlockPos(x, floor, z), door(heights, floor)));
        }
        return Optional.empty();
    }

    /** Ilha com chão em cima, nem fina nem grossa demais, e {@code freeBelow} blocos livres embaixo. */
    public static Optional<Hanging> findHanging(Structure.GenerationContext context, int footprint, int freeBelow) {
        int half = footprint / 2;
        next:
        for (int[] offset : OFFSETS) {
            int x = context.chunkPos().getMiddleBlockX() + offset[0] * STEP, z = context.chunkPos().getMiddleBlockZ() + offset[1] * STEP;
            if (!allowed(context, x, z, footprint)) continue;
            int surface = 0, underside = 0;
            for (int[] corner : new int[][] {{0, 0}, {-half, -half}, {half, half}, {-half, half}, {half, -half}}) {
                var column = context.chunkGenerator().getBaseColumn(x + corner[0], z + corner[1], context.heightAccessor(), context.randomState());
                int y = column.topBlockY(), top = y;
                if (y <= LOWEST_LAND) continue next;
                while (y > 0 && column.isSolid(y)) y--;
                if (corner[0] == 0) {
                    surface = top;
                    underside = y;
                    if (top - y < THINNEST || top - y > THICKEST) continue next;
                }
                // A torre começa sob o centro: nos cantos a rocha pode descer mais, mas não passar do primeiro andar.
                if (y < underside - 8) continue next;
                for (int d = 0; d < freeBelow; d++) if (y - d < 1 || column.isSolid(y - d)) continue next;
            }
            return Optional.of(new Hanging(new BlockPos(x, surface, z), underside));
        }
        return Optional.empty();
    }

    private static boolean allowed(Structure.GenerationContext context, int x, int z, int footprint) {
        double gap = CENTER_GAP + footprint / 2.0;
        return (double) x * x + (double) z * z >= gap * gap
            && context.validBiome().test(context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(100), QuartPos.fromBlock(z)));
    }

    private static int along(int cell, int footprint) { return cell * (footprint - 1) / 4 - footprint / 2; }

    private static int top(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
    }

    /** As 25 alturas de uma grade de {@code footprint} blocos em volta do ponto. */
    static int[] heights(Structure.GenerationContext context, int x, int z, int footprint) {
        int[] heights = new int[25];
        for (int cell = 0; cell < 25; cell++) heights[cell] = top(context, x + along(cell % 5, footprint), z + along(cell / 5, footprint));
        return heights;
    }

    static Rotation door(int[] heights, int floor) {
        int south = 0, west = 0, north = 0, east = 0;
        for (int i = 1; i < 4; i++) {
            south += Math.abs(heights[20 + i] - floor);
            north += Math.abs(heights[i] - floor);
            west += Math.abs(heights[i * 5] - floor);
            east += Math.abs(heights[i * 5 + 4] - floor);
        }
        int best = Math.min(Math.min(south, north), Math.min(west, east));
        return best == south ? Rotation.NONE : best == west ? Rotation.CLOCKWISE_90 : best == north ? Rotation.CLOCKWISE_180 : Rotation.COUNTERCLOCKWISE_90;
    }
}
