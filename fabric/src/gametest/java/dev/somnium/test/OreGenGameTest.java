package dev.somnium.test;

import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;

public class OreGenGameTest {
    private static ServerLevel plane(GameTestHelper helper) { return helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE); }

    private static double mean(GameTestHelper helper, String biome, List<ChunkPos> chunks, Block ore) {
        double mean = NightmareBlocksGameTest.count(plane(helper), chunks, ore) / (double) chunks.size();
        System.out.printf("MINERIO %s em %s: %.2f por chunk%n", ore, biome, mean);
        return mean;
    }

    private static void dream(GameTestHelper helper, String biome) {
        var chunks = NightmareBlocksGameTest.chunks(plane(helper), 200, 300, biome::equals);
        double lunarite = mean(helper, biome, chunks, SomniumBlocks.LUNARITE_ORE);
        int umbrite = NightmareBlocksGameTest.count(plane(helper), chunks.subList(0, 50), SomniumBlocks.UMBRITE_ORE);
        helper.assertTrue(lunarite >= 8 && lunarite <= 14 && umbrite == 0, "Lunarita " + lunarite + ", Umbrita " + umbrite);
        helper.succeed();
    }

    private static void nightmare(GameTestHelper helper, String biome) {
        var chunks = NightmareBlocksGameTest.chunks(plane(helper), 200, 2000, biome::equals);
        double umbrite = mean(helper, biome, chunks, SomniumBlocks.UMBRITE_ORE), wakefulness = mean(helper, biome, chunks, SomniumBlocks.WAKEFULNESS_ORE);
        int lunarite = NightmareBlocksGameTest.count(plane(helper), chunks.subList(0, 50), SomniumBlocks.LUNARITE_ORE);
        helper.assertTrue(umbrite >= 8 && umbrite <= 14 && lunarite == 0, "Umbrita " + umbrite + ", Lunarita " + lunarite);
        helper.assertTrue(wakefulness >= 2 && wakefulness <= 5, "Vigília " + wakefulness);
        helper.succeed();
    }

    @GameTest(maxTicks = 600)
    public void bosque(GameTestHelper helper) { dream(helper, "cloudgrove"); }

    @GameTest(maxTicks = 600)
    public void campos(GameTestHelper helper) { dream(helper, "spectral_lavender_fields"); }

    @GameTest(maxTicks = 600)
    public void floresta(GameTestHelper helper) { nightmare(helper, "paralysis_forest"); }

    @GameTest(maxTicks = 600)
    public void abismo(GameTestHelper helper) { nightmare(helper, "broken_clock_abyss"); }

    @GameTest(maxTicks = 600)
    public void tamanho(GameTestHelper helper) {
        ServerLevel plane = plane(helper);
        BlockPos center = new BlockPos(8, 230, -1992);
        for (var name : List.of("lunarite_ore", "umbrite_ore")) {
            boolean dream = name.startsWith("lunarite");
            Block stone = dream ? SomniumBlocks.DREAM_STONE : SomniumBlocks.INSOMNIA_STONE, ore = dream ? SomniumBlocks.LUNARITE_ORE : SomniumBlocks.UMBRITE_ORE;
            var cube = BlockPos.betweenClosedStream(center.offset(-7, -7, -7), center.offset(7, 7, 7)).map(BlockPos::immutable).toList();
            var feature = plane.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(Somnium.id(name));
            cube.forEach(pos -> plane.setBlock(pos, stone.defaultBlockState(), 2 | 16));
            int biggest = 0;
            for (int seed = 0; seed < 500; seed++) {
                feature.place(plane, plane.getChunkSource().getGenerator(), RandomSource.create(seed), center);
                int size = 0;
                for (BlockPos pos : cube) if (plane.getBlockState(pos).is(ore)) {
                    size++;
                    plane.setBlock(pos, stone.defaultBlockState(), 2 | 16);
                }
                biggest = Math.max(biggest, size);
            }
            cube.forEach(pos -> plane.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16));
            System.out.println("MINERIO maior veio de " + name + ": " + biggest);
            helper.assertTrue(biggest >= 2 && biggest <= 6, name + " chega a " + biggest);
        }
        helper.succeed();
    }
}
