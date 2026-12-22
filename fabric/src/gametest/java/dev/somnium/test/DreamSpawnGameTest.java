package dev.somnium.test;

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
        expect(helper, "cloudgrove", Map.of("cloud_allay", "1-2", "memory_firefly", "1-1"));
        expect(helper, "spectral_lavender_fields", Map.of("mist_ram", "2-4", "memory_firefly", "1-1"));
        expect(helper, "paralysis_forest", Map.of());
        expect(helper, "broken_clock_abyss", Map.of());
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, String biome, Map<String, String> expected) {
        var settings = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, Somnium.id(biome))).value()
            .getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
        Map<String, String> found = new TreeMap<>();
        for (MobCategory category : MobCategory.values()) for (var entry : settings.getMobsToSpawn(category).unwrap()) {
            helper.assertFalse(category == MobCategory.MONSTER, biome + " lista monstro");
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
