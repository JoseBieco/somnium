package dev.somnium.worldgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.MapCodec;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Árvore-nuvem: tronco em S, copas achatadas em camadas e fios de luz pendurados. Pequena, média ou grande. */
public record DreamTreeFeature() implements Feature {
    public static final MapCodec<DreamTreeFeature> CODEC = MapCodec.unit(new DreamTreeFeature());
    /** Folha mais longe que isto do tronco apodreceria. */
    private static final int REACH = LeavesBlock.DECAY_DISTANCE - 1;

    @Override
    public MapCodec<DreamTreeFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (BuiltGround.near(level, origin, 9)) return false;
        int roll = random.nextInt(10), size = roll < 4 ? 0 : roll < 8 ? 1 : 2;
        int height = new int[] {6, 10, 15}[size] + random.nextInt(3 + size);
        double bend = 1.2 + size, heading = random.nextDouble() * Math.TAU;
        Map<BlockPos, Direction.Axis> logs = new HashMap<>();
        List<BlockPos> trunk = new ArrayList<>();
        BlockPos last = origin;
        for (int up = 0; up < height; up++) {
            double t = (double) up / (height - 1), out = bend * Math.sin(1.5 * Math.PI * t), aside = 0.4 * bend * Math.sin(Math.TAU * t);
            BlockPos next = up < 2 ? origin.above(up) : origin.offset(
                (int) Math.round(out * Math.cos(heading) - aside * Math.sin(heading)), up, (int) Math.round(out * Math.sin(heading) + aside * Math.cos(heading)));
            line(logs, last, next);
            trunk.add(next);
            last = next;
        }
        logs.replaceAll((pos, axis) -> Direction.Axis.Y); // na curva, tora deitada mostraria os anéis
        for (BlockPos pos : trunk) if (!free(level, pos)) return false;

        Set<BlockPos> crown = new HashSet<>();
        cloud(crown, random, last, 3 + size);
        for (int i = 0; i < 2 + size; i++) { // galhos curtos dentro da copa: sem eles, a beirada apodreceria
            double angle = heading + i * Math.TAU / (2 + size);
            line(logs, last, last.offset((int) Math.round((1 + size) * Math.cos(angle)), 0, (int) Math.round((1 + size) * Math.sin(angle))));
        }
        int branches = size * 2;
        for (int i = 0; i < branches; i++) {
            BlockPos from = trunk.get((int) (height * (0.45 + 0.35 * i / branches)));
            double angle = heading + Math.PI + i * 2.4 + random.nextDouble() * 0.6; // 2,4 rad: cada galho longe do anterior
            int length = 3 + random.nextInt(1 + size);
            BlockPos tip = from.offset((int) Math.round(length * Math.cos(angle)), 1 + random.nextInt(2), (int) Math.round(length * Math.sin(angle)));
            line(logs, from, tip);
            cloud(crown, random, tip, 2 + random.nextInt(size));
        }
        if (size == 2) for (Direction side : Direction.Plane.HORIZONTAL) { // raízes que sobem pelo tronco
            BlockPos foot = origin.relative(side);
            if (random.nextInt(4) > 0 && level.getBlockState(foot.below()).isSolidRender()) line(logs, foot, foot.above(random.nextInt(2)));
        }

        level.setBlock(origin.below(), SomniumBlocks.DREAM_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        logs.keySet().removeIf(pos -> !free(level, pos));
        logs.forEach((pos, axis) -> level.setBlock(pos, SomniumBlocks.DREAM_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), Block.UPDATE_CLIENTS));
        crown.removeAll(logs.keySet());
        crown.removeIf(pos -> !free(level, pos));
        var leaves = grow(level, logs.keySet(), crown);
        for (BlockPos pos : leaves) if (random.nextInt(6) == 0) strand(level, pos.below(), 1 + random.nextInt(2 + size));
        return true;
    }

    /** Folhas na ordem da distância ao tronco; as que ficariam longe demais não nascem. */
    private static List<BlockPos> grow(WorldGenLevel level, Set<BlockPos> logs, Set<BlockPos> crown) {
        List<BlockPos> grown = new ArrayList<>();
        Map<BlockPos, Integer> distance = new HashMap<>();
        var queue = new ArrayDeque<>(logs);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            int next = distance.getOrDefault(pos, 0) + 1;
            if (next > REACH) continue;
            for (Direction side : Direction.values()) {
                BlockPos leaf = pos.relative(side);
                if (!crown.contains(leaf) || distance.putIfAbsent(leaf, next) != null) continue;
                level.setBlock(leaf, SomniumBlocks.DREAM_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, next), Block.UPDATE_CLIENTS);
                grown.add(leaf);
                queue.add(leaf);
            }
        }
        return grown;
    }

    /** Nuvem de base reta: um disco gordo com três tufos por cima. */
    private static void cloud(Set<BlockPos> crown, RandomSource random, BlockPos center, int radius) {
        puff(crown, center, radius + 0.3, Math.max(1.4, radius * 0.5));
        double turn = random.nextDouble() * Math.TAU;
        for (int i = 0; i < 3; i++) {
            double angle = turn + i * Math.TAU / 3, out = radius * 0.55, small = Math.max(1.3, radius * (0.5 + 0.12 * i));
            puff(crown, center.offset((int) Math.round(out * Math.cos(angle)), 1, (int) Math.round(out * Math.sin(angle))), small, small * 0.8);
        }
    }

    private static void puff(Set<BlockPos> crown, BlockPos center, double radius, double height) {
        int r = (int) Math.ceil(radius);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -1; y <= Math.ceil(height); y++)
            if ((x * x + z * z) / (radius * radius) + (y * y) / (height * height) <= 1) crown.add(center.offset(x, y, z));
    }

    private static void strand(WorldGenLevel level, BlockPos top, int length) {
        for (int i = 0; i < length && level.getBlockState(top.below(i)).isAir(); i++)
            level.setBlock(top.below(i), SomniumBlocks.LIGHT_STRAND.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void line(Map<BlockPos, Direction.Axis> logs, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        Direction.Axis axis = Math.abs(dy) == steps ? Direction.Axis.Y : Math.abs(dx) == steps ? Direction.Axis.X : Direction.Axis.Z;
        for (int i = 0; i <= steps; i++) {
            float t = steps == 0 ? 0 : (float) i / steps;
            logs.putIfAbsent(from.offset(Math.round(dx * t), Math.round(dy * t), Math.round(dz * t)), axis);
        }
    }

    private static boolean free(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }
}
