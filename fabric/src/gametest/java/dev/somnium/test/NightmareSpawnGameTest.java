package dev.somnium.test;

import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;

public class NightmareSpawnGameTest {
    static List<EntityType<?>> hostiles() {
        var oneiric = TagKey.create(Registries.ENTITY_TYPE, Somnium.id("oneiric"));
        return BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> t.builtInRegistryHolder().is(oneiric) && BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals(Somnium.MOD_ID)).<EntityType<?>>map(t -> t).toList();
    }

    @GameTest
    public void pacifico(GameTestHelper helper) {
        helper.assertTrue(hostiles().size() >= 2, "tag vazia");
        // Todo monstro do mod está na tag, e nenhum fica no Pacífico: é este sinal que o jogo usa para remover e para não gerar.
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Somnium.MOD_ID)) {
            helper.assertTrue(hostiles().contains(type) == (type.getCategory() == MobCategory.MONSTER), type + " fora da tag onírica");
            // A Sentinela sai sozinha, para as estátuas dela ficarem: ver StatueGameTest.pacifico. O Despertador e o João Pestana ficam, dormindo, e lá não acordam; o Relojoeiro Cego fica no conserto, e O Duplo é só um reflexo.
            if (type.getCategory() == MobCategory.MONSTER && type != SomniumEntities.PARALYSIS_SENTINEL && type != SomniumEntities.WAKER && type != SomniumEntities.SANDMAN && type != SomniumEntities.BLIND_WATCHMAKER && type != SomniumEntities.THE_DOUBLE) helper.assertFalse(type.isAllowedInPeaceful(), type + " fica no Pacífico");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void luz(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 21);
        BlockPos dark = arena.floor().offset(-15, 1, 0), lit = arena.floor().offset(8, 1, 0);
        arena.level().setBlock(lit.above(2), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 3), 2);
        helper.succeedWhen(() -> {
            helper.assertTrue(arena.level().getBrightness(LightLayer.BLOCK, lit) == 1 && arena.level().getBrightness(LightLayer.BLOCK, dark) == 0, "luz ainda não chegou");
            for (EntityType<?> type : hostiles()) {
                if (!type.canSerialize()) continue; // só existem na luta do Tecelão
                int inDark = 0, inLight = 0;
                for (int i = 0; i < 100; i++) {
                    if (SpawnPlacements.checkSpawnRules(type, arena.level(), EntitySpawnReason.NATURAL, dark, arena.level().getRandom())) inDark++;
                    if (SpawnPlacements.checkSpawnRules(type, arena.level(), EntitySpawnReason.NATURAL, lit, arena.level().getRandom())) inLight++;
                }
                helper.assertTrue(inDark > 0 && inLight == 0, type + ": " + inDark + " no escuro, " + inLight + " na luz");
            }
            arena.close();
        });
    }

    @GameTest
    public void listas(GameTestHelper helper) {
        DreamSpawnGameTest.expect(helper, "paralysis_forest", MobCategory.MONSTER, Map.of("crawling_phantom", "1-1", "distorted_vex", "2-4", "paralysis_sentinel", "1-1"));
        DreamSpawnGameTest.expect(helper, "broken_clock_abyss", MobCategory.MONSTER, Map.of("abyssal_phantom", "1-3", "pendulum_specter", "1-1", "cuckoo", "1-2"));
        DreamSpawnGameTest.expect(helper, "cloudgrove", MobCategory.MONSTER, Map.of("sleepwalker", "1-3"));
        DreamSpawnGameTest.expect(helper, "spectral_lavender_fields", MobCategory.MONSTER, Map.of());
        helper.succeed();
    }
}
