package dev.somnium.test;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

public class NightmareGenGameTest {
    private static ServerLevel plane(GameTestHelper helper) { return helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE); }

    private static BlockPos ground(ServerLevel plane, int x) {
        BlockPos center = new BlockPos(x, 230, -900);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -3, -10), center.offset(10, 16, 10)))
            plane.setBlock(pos, (pos.getY() <= 230 ? SomniumBlocks.INSOMNIA_STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2 | 16);
        return center;
    }

    private static boolean place(ServerLevel plane, String feature, BlockPos pos, int seed) {
        return plane.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(Somnium.id(feature)).place(plane, plane.getChunkSource().getGenerator(), RandomSource.create(seed), pos);
    }

    @GameTest
    public void arvore(GameTestHelper helper) {
        ServerLevel plane = plane(helper);
        int trees = 0, webs = 0;
        Set<Integer> shapes = new HashSet<>();
        for (int seed = 0; seed < 10; seed++) {
            BlockPos center = ground(plane, 5000);
            if (!place(plane, "paralysis_tree", center.above(), seed)) continue;
            trees++;
            int logs = 0, fingers = 0, top = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, 1, -10), center.offset(10, 16, 10))) {
                var state = plane.getBlockState(pos);
                if (state.is(SomniumBlocks.PARALYSIS_LOG)) logs++;
                else if (state.is(SomniumBlocks.SPECTRAL_COBWEB)) webs++;
                else if (state.is(SomniumBlocks.PARALYSIS_BRANCH)) {
                    fingers++;
                    boolean held = false;
                    for (var side : net.minecraft.core.Direction.values()) held |= !plane.getBlockState(pos.relative(side)).isAir();
                    helper.assertTrue(held, "dedo solto em " + pos);
                }
                else helper.assertTrue(state.isAir(), "bloco estranho na árvore: " + state);
            }
            for (int y = 1; y <= 16; y++) for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) if (plane.getBlockState(center.offset(x, y, z)).is(SomniumBlocks.PARALYSIS_BRANCH)) top = y;
            shapes.add(top);
            helper.assertTrue(logs >= 16, "só " + logs + " troncos");
            helper.assertTrue(fingers >= 6, "só " + fingers + " dedos");
            helper.assertTrue(plane.getBlockState(center).is(SomniumBlocks.INSOMNIA_STONE), "chão virou " + plane.getBlockState(center));
        }
        helper.assertTrue(trees == 10 && webs > 0, trees + " árvores, " + webs + " teias");
        helper.assertTrue(shapes.size() >= 3, "árvores todas iguais: " + shapes);
        helper.assertFalse(place(plane, "paralysis_tree", new BlockPos(5200, 230, -900), 1), "nasceu no vazio");
        helper.succeed();
    }

    @GameTest
    public void engrenagem(GameTestHelper helper) {
        ServerLevel plane = plane(helper);
        Set<Integer> sizes = new HashSet<>();
        for (int seed = 0; seed < 12; seed++) {
            BlockPos center = ground(plane, 5100);
            helper.assertTrue(place(plane, "giant_gear", center.above(), seed), "não nasceu em chão bom");
            int height = 0;
            boolean touches = false;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, 1, -10), center.offset(10, 16, 10))) {
                var state = plane.getBlockState(pos);
                if (state.isAir()) continue;
                helper.assertTrue(state.is(SomniumBlocks.STONE_GEAR), "bloco estranho: " + state);
                height = Math.max(height, pos.getY() - center.getY());
                touches |= pos.getY() == center.getY() + 1;
            }
            helper.assertTrue(touches, "engrenagem flutuando");
            helper.assertTrue(height >= 7 && height <= 12, "altura " + height);
            sizes.add(height);
        }
        helper.assertTrue(sizes.size() >= 2, "sempre do mesmo tamanho");
        helper.assertFalse(place(plane, "giant_gear", new BlockPos(5200, 230, -900), 1), "nasceu no vazio");
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void floresta(GameTestHelper helper) {
        ServerLevel plane = plane(helper);
        var chunks = NightmareBlocksGameTest.chunks(plane, 50, 2000, b -> b.equals("paralysis_forest"));
        int land = 0;
        for (var chunk : chunks) if (plane.getChunk(chunk.x(), chunk.z()).getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) > 40) land++;
        int logs = NightmareBlocksGameTest.count(plane, chunks, SomniumBlocks.PARALYSIS_LOG), webs = NightmareBlocksGameTest.count(plane, chunks, SomniumBlocks.SPECTRAL_COBWEB);
        int gears = NightmareBlocksGameTest.count(plane, NightmareBlocksGameTest.chunks(plane, 50, 2000, b -> b.equals("broken_clock_abyss")), SomniumBlocks.STONE_GEAR);
        System.out.println("FLORESTA: " + land + " chunks com chão, " + logs + " troncos, " + webs + " teias; ABISMO: " + gears + " engrenagens");
        helper.assertTrue(land > 0 && logs >= land && webs >= land && gears > 0, land + " chunks, " + logs + " troncos, " + webs + " teias, " + gears + " engrenagens");
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void sonhoLimpo(GameTestHelper helper) {
        ServerLevel plane = plane(helper);
        var chunks = NightmareBlocksGameTest.chunks(plane, 50, 300, NightmareBlocksGameTest.NIGHTMARE.negate());
        for (Block block : new Block[] {SomniumBlocks.PARALYSIS_LOG, SomniumBlocks.SPECTRAL_COBWEB, SomniumBlocks.STONE_GEAR, SomniumBlocks.TIME_SAND, SomniumBlocks.WAKEFULNESS_ORE, SomniumBlocks.UMBRITE_ORE, SomniumBlocks.INSOMNIA_BRICKS})
            helper.assertValueEqual(NightmareBlocksGameTest.count(plane, chunks, block), 0, block + " no Sonho");
        helper.succeed();
    }
}
