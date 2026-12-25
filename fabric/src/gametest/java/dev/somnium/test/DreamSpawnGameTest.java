package dev.somnium.test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.travel.SafeSpot;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;

public class DreamSpawnGameTest {
    @GameTest(maxTicks = 100, skyAccess = true)
    public void carneiroNasce(GameTestHelper helper) {
        BlockPos grass = new BlockPos(2, 1, 2), stone = new BlockPos(5, 1, 5);
        helper.setBlock(grass, SomniumBlocks.DREAM_GRASS_BLOCK);
        helper.setBlock(stone, SomniumBlocks.DREAM_STONE);
        helper.succeedWhen(() -> {
            helper.assertTrue(canSpawn(helper, grass), "não nasce em Grama Onírica");
            helper.assertFalse(canSpawn(helper, stone), "nasce em pedra");
        });
    }

    private static boolean canSpawn(GameTestHelper helper, BlockPos ground) {
        return SpawnPlacements.checkSpawnRules(SomniumEntities.MIST_RAM, helper.getLevel(), EntitySpawnReason.NATURAL, helper.absolutePos(ground.above()), helper.getLevel().getRandom());
    }

    @GameTest
    public void listas(GameTestHelper helper) {
        expect(helper, "cloudgrove", null, Map.of("cloud_allay", "1-2", "memory_firefly", "1-1", "pillow_owl", "1-1", "sleepwalker", "1-3"));
        expect(helper, "spectral_lavender_fields", null, Map.of("mist_ram", "2-4", "memory_firefly", "1-1"));
        helper.succeed();
    }

    /** O controle que o jogo usa para espaçar os Endermen na Floresta Distorcida. */
    @GameTest
    public void orcamento(GameTestHelper helper) {
        var cost = spawns(helper, "cloudgrove").getMobSpawnCost(SomniumEntities.SLEEPWALKER);
        helper.assertTrue(cost != null && cost.charge() == 1 && cost.energyBudget() == 0.35, "orçamento: " + cost);
        helper.succeed();
    }

    /** No escuro, nenhum a 199 blocos do centro, e algum a 201. */
    @GameTest(maxTicks = 200)
    public void longeDoCentro(GameTestHelper helper) {
        var plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        BlockPos near = new BlockPos(0, 240, 199), far = new BlockPos(0, 240, 201);
        for (int x = -1; x <= 1; x++) for (int z = 11; z <= 13; z++) plane.setChunkForced(x, z, true);
        for (BlockPos pos : List.of(near, far)) plane.setBlock(pos.below(), SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
        int[] found = {0};
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            for (int i = 0; i < 2000; i++) {
                helper.assertFalse(sleepwalks(plane, near), "nasceu a 199 blocos");
                if (sleepwalks(plane, far)) found[0]++;
            }
            for (BlockPos pos : List.of(near, far)) plane.removeBlock(pos.below(), false);
            for (int x = -1; x <= 1; x++) for (int z = 11; z <= 13; z++) plane.setChunkForced(x, z, false);
            helper.assertTrue(found[0] > 0, "nenhum a 201 blocos");
        }).thenSucceed();
    }

    private static boolean sleepwalks(ServerLevel level, BlockPos pos) { return SpawnPlacements.checkSpawnRules(SomniumEntities.SLEEPWALKER, level, EntitySpawnReason.NATURAL, pos, level.getRandom()); }

    private static MobSpawnSettings spawns(GameTestHelper helper, String biome) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, Somnium.id(biome))).value()
            .getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
    }

    /** {@code only} nulo confere todas as categorias. */
    static void expect(GameTestHelper helper, String biome, MobCategory only, Map<String, String> expected) {
        var settings = spawns(helper, biome);
        Map<String, String> found = new TreeMap<>();
        for (MobCategory category : MobCategory.values()) for (var entry : settings.getMobsToSpawn(category).unwrap()) {
            if (only != null && category != only) continue;
            var data = entry.value();
            found.put(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(data.type()).getPath(), data.count().minInclusive() + "-" + data.count().maxInclusive());
        }
        helper.assertTrue(found.equals(expected), biome + ": " + found);
    }

    /** Cama encostada no arco, com o resto em volta fechado: o vão do portal não conta como lugar livre. */
    @GameTest
    public void chegadaForaDoPortal(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 6, 6)) helper.setBlock(pos, Blocks.STONE);
        BlockPos bed = new BlockPos(3, 2, 3);
        for (int y = 2; y <= 3; y++) helper.setBlock(new BlockPos(4, y, 3), SomniumBlocks.AWAKENING_PORTAL);
        var spot = SafeSpot.near(helper.getLevel(), helper.absolutePos(bed));
        helper.assertTrue(spot.isEmpty(), "chegaria dentro do portal: " + spot);
        helper.succeed();
    }
}
