package dev.somnium.test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.RadialProfile;
import dev.somnium.worldgen.RadialZoneFunction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.phys.Vec3;

public class DimensionGameTest {
    private static ServerLevel plane(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        helper.assertTrue(level != null, "a dimensão não existe");
        return level;
    }

    @GameTest
    public void calibracao(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        var zone = (RadialZoneFunction) level.registryAccess().lookupOrThrow(Registries.DENSITY_FUNCTION).getValueOrThrow(
            net.minecraft.resources.ResourceKey.create(Registries.DENSITY_FUNCTION, Somnium.id("radial_zone")));
        var sampler = level.getChunkSource().randomState().getSampler(zone.nightmare());
        Random random = new Random(1);
        int n = 1_000_000, below = 0;
        double sum = 0, squares = 0;
        for (int i = 0; i < n; i++) {
            double v = sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, random.nextInt(-100_000, 100_001), 0, random.nextInt(-100_000, 100_001));
            sum += v;
            squares += v * v;
            if (RadialProfile.toUniform(v, zone.sigma()) < 0.425) below++;
        }
        double deviation = Math.sqrt(squares / n - (sum / n) * (sum / n)), fraction = below / (double) n;
        System.out.println("CALIB desvio=" + deviation + " fração=" + fraction);
        helper.assertTrue(Math.abs(deviation - zone.sigma()) / deviation < 0.03, "desvio medido " + deviation + ", sigma " + zone.sigma());
        helper.assertTrue(Math.abs(fraction - 0.425) <= 0.05, "fração " + fraction);
        helper.succeed();
    }

    @GameTest
    public void centroSemPesadelo(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
        Set<String> near = new HashSet<>(), all = new HashSet<>();
        for (int x = -3000; x <= 3000; x += 16) for (int z = -3000; z <= 3000; z += 16) {
            String biome = biomes.getNoiseBiome(x >> 2, 25, z >> 2).unwrapKey().orElseThrow().identifier().getPath();
            all.add(biome);
            if (Math.hypot(x, z) <= 590) near.add(biome);
        }
        helper.assertTrue(near.equals(Set.of("cloudgrove", "spectral_lavender_fields")), "perto do centro: " + near);
        helper.assertTrue(all.size() == 4, "biomas até 3.000 blocos: " + all);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void alturaDasIlhas(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        Random random = new Random(7);
        int withLand = 0, raw = 0;
        for (int i = 0; i < 64; i++) {
            double angle = random.nextDouble() * Math.PI * 2, r = 2000 * Math.sqrt(random.nextDouble());
            int cx = (int) (Math.cos(angle) * r) >> 4, cz = (int) (Math.sin(angle) * r) >> 4;
            var chunk = level.getChunk(cx, cz, ChunkStatus.TERRAIN);
            boolean land = false, decorated = false; // outro teste já pode ter posto árvores e minérios nele, ou num vizinho, e a decoração passa da borda
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) decorated |= level.getChunk(cx + x, cz + z, ChunkStatus.EMPTY).getPersistedStatus().isAfter(ChunkStatus.TERRAIN);
            for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, 255, 15)) {
                var state = chunk.getBlockState(pos);
                if (state.isAir()) continue;
                land = true;
                if (decorated) break;
                helper.assertTrue(pos.getY() >= 64 && pos.getY() <= 176, "bloco em y=" + pos.getY());
                helper.assertTrue(state.is(SomniumBlocks.DREAM_GRASS_BLOCK) || state.is(SomniumBlocks.DREAM_DIRT) || state.is(SomniumBlocks.DREAM_STONE)
                    || state.is(SomniumBlocks.INSOMNIA_STONE), "bloco inesperado: " + state);
            }
            if (land) withLand++;
            if (land && !decorated) raw++;
        }
        System.out.println("CALIB chunks com terra=" + withLand + "/64");
        helper.assertTrue(withLand >= 32, "só " + withLand + " de 64 chunks têm terra");
        helper.assertTrue(raw >= 16, "só " + raw + " ainda crus para conferir");
        helper.succeed();
    }

    @GameTest(dimension = "somnium_insomnia_plane:insomnia_plane")
    public void camasNaoFuncionam(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(2.5, 1, 1.5));
        for (Block bed : new Block[] {Blocks.BED.pick(DyeColor.RED), Blocks.STRAW_BED}) {
            BlockPos foot = new BlockPos(2, 1, 2), head = foot.east();
            var state = bed.defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST);
            helper.setBlock(foot, state, 2 | 16);
            helper.setBlock(head, state.setValue(AbstractBedBlock.PART, BedPart.HEAD), 2 | 16);
            helper.useBlock(foot, player);
            helper.assertTrue(!player.isSleeping(), "dormiu em " + bed);
            helper.assertBlockPresent(bed, foot);
            helper.assertBlockPresent(bed, head);
        }
        helper.assertTrue(player.getRespawnConfig() == null, "definiu ponto de renascimento");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void gramaDropaTerra(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var grass = SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState();
        var bare = Block.getDrops(grass, helper.getLevel(), pos, null, null, new ItemStack(Items.IRON_SHOVEL));
        helper.assertTrue(bare.size() == 1 && bare.getFirst().is(SomniumBlocks.DREAM_DIRT.asItem()), "sem Toque Suave: " + bare);
        ItemStack silk = new ItemStack(Items.IRON_SHOVEL);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        var silked = Block.getDrops(grass, helper.getLevel(), pos, null, null, silk);
        helper.assertTrue(silked.size() == 1 && silked.getFirst().is(SomniumBlocks.DREAM_GRASS_BLOCK.asItem()), "com Toque Suave: " + silked);
        for (Block stone : new Block[] {SomniumBlocks.DREAM_STONE, SomniumBlocks.INSOMNIA_STONE}) {
            helper.assertTrue(!new ItemStack(Items.IRON_SHOVEL).isCorrectToolForDrops(stone.defaultBlockState()), "pá não deveria servir");
            helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(stone.defaultBlockState()), "picareta deveria servir");
            var drops = Block.getDrops(stone.defaultBlockState(), helper.getLevel(), pos, null, null, new ItemStack(Items.WOODEN_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(stone.asItem()), "drop: " + drops);
        }
        helper.succeed();
    }
}
