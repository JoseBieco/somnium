package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.ShallowPondFeature;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;

public class VegetationGameTest {
    /** Três portes, tronco torto, copa que não apodrece e fios de luz presos nela. */
    @GameTest(maxTicks = 200)
    public void mudaCresce(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        var tree = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(SomniumBlocks.DREAM_TREE);
        helper.assertTrue(tree != null, "a árvore não existe");
        BlockPos ground = new BlockPos(-400, 180, -400), base = ground.above();
        int min = 99, max = 0, crooked = 0, strands = 0;
        for (int seed = 0; seed < 20; seed++) {
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-14, 0, -14), base.offset(14, 30, 14))) if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            level.setBlock(ground, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
            helper.assertTrue(tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), base), "não cresceu com a semente " + seed);
            int top = 0, aside = 0, leaves = 0;
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-14, 0, -14), base.offset(14, 30, 14))) {
                var state = level.getBlockState(pos);
                int up = pos.getY() - base.getY();
                if (state.is(SomniumBlocks.DREAM_LOG)) {
                    top = Math.max(top, up + 1);
                    if (pos.getX() != base.getX() || pos.getZ() != base.getZ()) aside++;
                } else if (state.is(SomniumBlocks.DREAM_LEAVES)) {
                    leaves++;
                    int distance = state.getValue(LeavesBlock.DISTANCE), nearest = 7;
                    for (Direction side : Direction.values()) {
                        var other = level.getBlockState(pos.relative(side));
                        nearest = Math.min(nearest, other.is(SomniumBlocks.DREAM_LOG) ? 1 : other.is(SomniumBlocks.DREAM_LEAVES) ? other.getValue(LeavesBlock.DISTANCE) + 1 : 7);
                    }
                    helper.assertTrue(distance < 7 && distance == nearest, "folha a " + distance + ", vizinhos dizem " + nearest + ", em " + pos);
                } else if (!state.isAir()) {
                    strands++;
                    helper.assertTrue(state.canSurvive(level, pos), "solto em " + pos + ": " + state);
                }
            }
            helper.assertTrue(leaves > 30, "copa de " + leaves + " folhas");
            if (aside > 0) crooked++;
            min = Math.min(min, top);
            max = Math.max(max, top);
            helper.assertTrue(level.getBlockState(ground).is(SomniumBlocks.DREAM_DIRT), "sob o tronco: " + level.getBlockState(ground));
        }
        System.out.println("ÁRVORE DO SONHO: de " + min + " a " + max + ", tortas " + crooked + ", fios " + strands);
        helper.assertTrue(min <= 9 && max >= 15 && max <= 20, "troncos de " + min + " a " + max);
        helper.assertTrue(crooked == 20 && strands > 20, "tortas " + crooked + ", fios " + strands);
        level.setBlock(base, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
        helper.assertFalse(tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(1), base), "nasceu dentro de um bloco");
        helper.succeed();
    }

    /** Quadrado de 6×6 chunks, fora da Clareira, todo no bioma pedido e com ilha e vazio. A semente muda a cada execução. */
    static ChunkPos findArea(ServerLevel plane, String biome) {
        var source = plane.getChunkSource();
        var biomes = source.getGenerator().getBiomeSource().createUncachedResolver(source.randomState());
        for (int r = 9; r < 34; r++) for (int cx = -r; cx <= r; cx++) for (int cz : new int[] {-r, r}) {
            boolean all = true;
            for (int x = 0; x <= 96 && all; x += 24) for (int z = 0; z <= 96 && all; z += 24)
                all = biomes.getNoiseBiome((cx * 16 + x) >> 2, 25, (cz * 16 + z) >> 2).unwrapKey().orElseThrow().identifier().getPath().equals(biome);
            if (!all) continue;
            int land = 0;
            for (int x = 8; x < 96; x += 20) for (int z = 8; z < 96; z += 20)
                if (source.getGenerator().getFirstFreeHeight(cx * 16 + x, cz * 16 + z, Heightmap.Types.WORLD_SURFACE_WG, plane, source.randomState()) > 64) land++;
            if (land >= 8 && land <= 18) return new ChunkPos(cx, cz);
        }
        throw new AssertionError("nenhuma área de " + biome);
    }

    /** Ilha plana de {@code size}×{@code size} no alto do Plano, longe de tudo. */
    static BlockPos platform(ServerLevel plane, int x, int size, int depth) {
        BlockPos center = new BlockPos(x, 230, -400);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-size / 2, 1 - depth, -size / 2), center.offset(size / 2, 0, size / 2)))
            plane.setBlock(pos, (pos.getY() == 230 ? SomniumBlocks.DREAM_GRASS_BLOCK : SomniumBlocks.DREAM_DIRT).defaultBlockState(), 2 | 16);
        return center;
    }

    @GameTest
    public void lagoSoEmChaoFirme(GameTestHelper helper) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        var generator = plane.getChunkSource().getGenerator();
        var pond = new ShallowPondFeature();
        BlockPos good = platform(plane, 0, 15, 3), thin = platform(plane, 40, 15, 2), narrow = platform(plane, 80, 9, 3), hole = platform(plane, 120, 15, 3);
        plane.removeBlock(hole.offset(4, 0, 0), false);
        for (int seed = 0; seed < 10; seed++) for (BlockPos bad : new BlockPos[] {thin, narrow, hole})
            helper.assertFalse(pond.place(plane, generator, RandomSource.create(seed), bad.above()), "lago em chão ruim: " + bad);
        helper.assertTrue(pond.place(plane, generator, RandomSource.create(1), good.above()), "não nasceu em chão bom");
        helper.assertTrue(plane.getBlockState(good).is(Blocks.WATER) && plane.getBlockState(good.offset(3, 0, 0)).is(Blocks.WATER), "sem água");
        helper.assertTrue(plane.getBlockState(good.below()).is(SomniumBlocks.DREAM_DIRT) && plane.getBlockState(good.offset(6, 0, 0)).is(SomniumBlocks.DREAM_GRASS_BLOCK), "margem ou fundo errado");
        helper.succeed();
    }

    private static boolean solid(ServerLevel level, BlockPos pos) { return level.getBlockState(pos).isSolidRender(); }

    @GameTest(maxTicks = 200)
    public void bosqueGerado(GameTestHelper helper) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        ChunkPos area = findArea(plane, "cloudgrove");
        int water = 0, cloud = 0, logs = 0, land = 0;
        BlockPos from = new BlockPos(area.x() * 16, 0, area.z() * 16);
        for (int x = 0; x < 96; x++) for (int z = 0; z < 96; z++) {
            plane.getChunk((from.getX() + x) >> 4, (from.getZ() + z) >> 4); // sem isto, getHeight responde vazio
            int top = plane.getHeight(Heightmap.Types.WORLD_SURFACE, from.getX() + x, from.getZ() + z);
            if (top > 64) land++;
            for (int y = 64; y <= top; y++) {
                BlockPos pos = from.offset(x, y, z);
                var state = plane.getBlockState(pos);
                if (state.is(SomniumBlocks.DREAM_LOG)) logs++;
                if (state.is(Blocks.WATER)) {
                    water++;
                    helper.assertTrue(solid(plane, pos.below()), "água sem chão em " + pos);
                    for (Direction side : Direction.Plane.HORIZONTAL)
                        helper.assertTrue(plane.getBlockState(pos.relative(side)).is(Blocks.WATER) || solid(plane, pos.relative(side)), "água escorre em " + pos);
                }
                if (state.is(SomniumBlocks.DENSE_CLOUD)) {
                    cloud++;
                    boolean near = false;
                    for (Direction side : Direction.Plane.HORIZONTAL) for (int d = 0; d <= 3; d++) for (int up = 0; up <= 1; up++) {
                        var other = plane.getBlockState(pos.relative(side, d).above(up));
                        near |= other.isSolidRender() && !other.is(SomniumBlocks.DENSE_CLOUD);
                    }
                    helper.assertTrue(near, "nuvem longe da ilha em " + pos);
                }
            }
        }
        System.out.println("BOSQUE em " + area + ": terra " + land + "/9216, toras " + logs + ", nuvens " + cloud + ", água " + water);
        helper.assertTrue(logs > 0 && cloud > 0, "toras " + logs + ", nuvens " + cloud + ", água " + water);
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void camposGerados(GameTestHelper helper) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        ChunkPos area = findArea(plane, "spectral_lavender_fields");
        int small = 0;
        int[] giant = new int[3];
        for (int x = 0; x < 96; x++) for (int z = 0; z < 96; z++) for (int y = 64; y < 180; y++) {
            var state = plane.getBlockState(new BlockPos(area.x() * 16 + x, y, area.z() * 16 + z));
            if (state.is(SomniumBlocks.SPECTRAL_LAVENDER)) small++;
            if (state.is(SomniumBlocks.GIANT_SPECTRAL_LAVENDER)) giant[state.getValue(dev.somnium.block.GiantLavenderBlock.PART)]++;
        }
        System.out.println("CAMPOS em " + area + ": lavandas " + small + ", gigantes " + giant[0]);
        helper.assertTrue(small > 50 && giant[0] > 0 && giant[0] == giant[1] && giant[1] == giant[2], "lavandas " + small + ", gigantes " + java.util.Arrays.toString(giant));
        helper.succeed();
    }
}
