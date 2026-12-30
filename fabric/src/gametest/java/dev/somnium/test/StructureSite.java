package dev.somnium.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

/** O servidor de GameTest nasce com estruturas desligadas: aqui o teste acha o lugar e constrói na mão, chunk a chunk, como o jogo faria. */
final class StructureSite {
    private StructureSite() {}

    static ServerLevel plane(GameTestHelper helper) { return helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE); }

    static Holder<Structure> structure(ServerLevel plane, String id) {
        return plane.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, id.contains(":") ? Identifier.parse(id) : Somnium.id(id)));
    }

    static RandomState randomState(ServerLevel plane, long seed) {
        var generator = (NoiseBasedChunkGenerator) plane.getChunkSource().getGenerator();
        return RandomState.createForTesting(plane.registryAccess().lookupOrThrow(Registries.NOISE), seed, generator.generatorSettings().value());
    }

    /** Só o cálculo, sem tocar no mundo. Nulo se o lugar não serve. */
    static StructureStart start(ServerLevel plane, String id, RandomState state, long seed, ChunkPos chunk) {
        var structure = structure(plane, id);
        var generator = plane.getChunkSource().getGenerator();
        return structure.value().generate(structure, plane.dimension(), plane.registryAccess(), generator, generator.getBiomeSource(), state.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), state,
            plane.getStructureTemplateManager(), seed, chunk, plane, structure.value().biomes()::contains);
    }

    /** As primeiras {@code count} que servem, a partir de {@code from} blocos do centro, em grade de {@code step} chunks. */
    static List<StructureStart> starts(ServerLevel plane, String id, RandomState state, long seed, int count, int from, int step) {
        var found = new ArrayList<StructureStart>();
        for (int r = from / 16 / step; r < 1000 / step; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
            var start = start(plane, id, state, seed, new ChunkPos(x * step, z * step));
            if (start != null) found.add(start);
            if (found.size() == count) return found;
        }
        throw new AssertionError("só " + found.size() + " de " + id);
    }

    /** Uma por teste: dois testes não podem construir no mesmo lugar. */
    static StructureStart build(GameTestHelper helper, String id, int index) {
        ServerLevel plane = plane(helper);
        return build(helper, id, plane.getSeed(), index, 1).getFirst();
    }

    static List<StructureStart> build(GameTestHelper helper, String id, long seed, int index, int count) {
        ServerLevel plane = plane(helper);
        var starts = starts(plane, id, plane.getChunkSource().randomState(), seed, index + count, region(id), 7).subList(index, index + count);
        for (var start : starts) for (ChunkPos chunk : chunks(start)) place(plane, start, chunk);
        return starts;
    }

    /** Cada estrutura constrói num anel só dela: os testes rodam juntos e um apagaria as entidades do outro. Até 2.000 mede o DimensionGameTest. */
    static int region(String id) {
        return switch (id) {
            case "allay_gazebo" -> 2200;
            case "hanging_windmill" -> 2800;
            case "forgotten_observatory" -> 3400;
            case "paralysis_crypt" -> 4000;
            case "inverted_pendulum_tower" -> 4600;
            case "forgotten_bed" -> 5200;
            case "empty_pen" -> 5600;
            case "statue_circle" -> 6000;
            case "fallen_hand" -> 6400;
            case "cloud_nursery" -> 6800;
            case "locked_room" -> 7200;
            case "watchmaker_workshop" -> 7600;
            case "lavender_maze" -> 8000;
            case "wardrobe_manor" -> 8600;
            case "dawn_tower" -> 9400;
            case "false_clearing" -> 10200;
            case "sand_castle" -> 11200;
            case "still_cathedral" -> 12400;
            case "mirror_house" -> 13600;
            default -> 0;
        };
    }

    static List<ChunkPos> chunks(StructureStart start) {
        BoundingBox box = start.getBoundingBox();
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).toList();
    }

    static void place(ServerLevel plane, StructureStart start, ChunkPos chunk) {
        plane.getChunk(chunk.x(), chunk.z());
        plane.setChunkForced(chunk.x(), chunk.z(), true);
        start.placeInChunk(plane, plane.structureManager(), plane.getChunkSource().getGenerator(), RandomSource.create(chunk.pack()),
            new BoundingBox(chunk.getMinBlockX(), plane.getMinY() + 1, chunk.getMinBlockZ(), chunk.getMaxBlockX(), plane.getMaxY(), chunk.getMaxBlockZ()), chunk);
    }

    static void release(ServerLevel plane, StructureStart start) {
        plane.getEntities((Entity) null, AABB.of(start.getBoundingBox()).inflate(6), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        for (ChunkPos chunk : chunks(start)) plane.setChunkForced(chunk.x(), chunk.z(), false);
    }

    static <T extends Entity> List<T> entities(ServerLevel plane, StructureStart start, Class<T> type) {
        NightmareArena.await(plane, chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        return plane.getEntitiesOfClass(type, AABB.of(start.getBoundingBox()).inflate(6));
    }

    static List<BlockPos> find(ServerLevel plane, StructureStart start, Predicate<net.minecraft.world.level.block.state.BlockState> wanted) {
        var found = new ArrayList<BlockPos>();
        BoundingBox box = start.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) if (wanted.test(plane.getBlockState(pos))) found.add(pos.immutable());
        return found;
    }

    static List<BlockPos> find(ServerLevel plane, StructureStart start, Block block) { return find(plane, start, state -> state.is(block)); }

    /** Todo lugar onde um jogador fica em pé, andando desde {@code from} sem quebrar nada: um passo, um degrau, uma escada de mão ou uma queda de até 3. */
    static Set<BlockPos> walk(ServerLevel plane, BlockPos from, BoundingBox limits) { return walk(plane, from, limits, 0); }

    /** @param leap o maior vão que se salta correndo, em blocos, subindo até um */
    static Set<BlockPos> walk(ServerLevel plane, BlockPos from, BoundingBox limits, int leap) {
        var seen = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        seen.add(from);
        queue.add(from);
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            var next = new ArrayList<BlockPos>();
            boolean climbing = climbs(plane, at);
            if (climbing || climbs(plane, at.below())) next.add(at.below());
            if (climbing) next.add(at.above());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos to = at.relative(side);
                next.add(to);
                if (free(plane, at.above(2))) next.add(to.above());
                for (int drop = 1; drop <= 3 && free(plane, to) && free(plane, to.above()) && free(plane, to.below(drop)); drop++) next.add(to.below(drop));
            }
            if (leap > 0 && free(plane, at.above(2))) for (int dx = -leap - 1; dx <= leap + 1; dx++) for (int dz = -leap - 1; dz <= leap + 1; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) < 2) continue;
                for (int up = -1; up <= 1; up++) if (clear(plane, at, dx, dz)) next.add(at.offset(dx, up, dz));
            }
            next.removeIf(to -> to.getY() > at.getY() && plane.getBlockState(to.below()).is(dev.somnium.registry.SomniumBlocks.CASTLE_SLIDE)); // o escorregador empurra para baixo
            for (BlockPos to : next) if (limits.isInside(to) && free(plane, to) && free(plane, to.above()) && (stands(plane, to) || climbs(plane, to)) && seen.add(to)) queue.add(to);
        }
        return seen;
    }

    /** O corpo de quem salta passa um bloco acima do ponto de partida, por todo o vão. */
    private static boolean clear(ServerLevel plane, BlockPos at, int dx, int dz) {
        for (int i = 1; i <= 8; i++) {
            BlockPos way = at.offset(Math.round(dx * i / 8F), 1, Math.round(dz * i / 8F));
            if (!free(plane, way) || !free(plane, way.above())) return false;
        }
        return true;
    }

    private static boolean climbs(ServerLevel plane, BlockPos pos) { return plane.getBlockState(pos).is(BlockTags.CLIMBABLE); }

    private static boolean free(ServerLevel plane, BlockPos pos) { return climbs(plane, pos) || plane.getBlockState(pos).getCollisionShape(plane, pos).isEmpty(); }

    private static boolean stands(ServerLevel plane, BlockPos pos) {
        var shape = plane.getBlockState(pos.below()).getCollisionShape(plane, pos.below());
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) <= 1;
    }

    /** Dá para abrir o bloco de algum dos lugares alcançados? */
    static boolean reaches(Set<BlockPos> walked, BlockPos target) { return walked.stream().anyMatch(at -> at.distManhattan(target) <= 2); }

    /** O chão do lado de fora da borda da base, na altura do piso: é por ali que se chega. */
    static List<BlockPos> around(ServerLevel plane, BoundingBox box, int floor) {
        var found = new ArrayList<BlockPos>();
        for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) {
            if (x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()) continue;
            for (int y = floor; y <= floor + 2; y++) {
                BlockPos at = new BlockPos(x, y, z);
                if (free(plane, at) && free(plane, at.above()) && stands(plane, at)) found.add(at);
            }
        }
        return found;
    }

    static boolean hasLoot(ServerLevel plane, BlockPos chest, String table) {
        return plane.getBlockEntity(chest) instanceof RandomizableContainer container && container.getLootTable() != null && container.getLootTable().identifier().equals(Somnium.id("chests/" + table));
    }
}
