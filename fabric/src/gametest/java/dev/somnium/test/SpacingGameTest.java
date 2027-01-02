package dev.somnium.test;

import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.somnium.Somnium;
import dev.somnium.worldgen.structure.RadialSpreadPlacement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement.ExclusionZone;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement.FrequencyReductionMethod;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** A distância entre lugares: um conjunto pode evitar vários outros, o que o jogo não oferece. */
public class SpacingGameTest {
    static Holder<StructureSet> set(ServerLevel plane, String id) {
        return plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Somnium.id(id)));
    }

    static ChunkGeneratorStructureState state(ServerLevel plane, long seed) {
        var state = ChunkGeneratorStructureState.createForNormal(StructureSite.randomState(plane, seed), seed, new ChunkPos(0, 0),
            plane.getChunkSource().getGenerator().getBiomeSource(), plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET));
        state.ensureStructuresGenerated();
        return state;
    }

    private static int count(BiPredicate<Integer, Integer> wanted) {
        int found = 0;
        for (int x = -200; x <= 200; x++) for (int z = -200; z <= 200; z++) if (wanted.test(x, z)) found++;
        return found;
    }

    @GameTest
    public void evitaTodos(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var state = state(plane, 5);
        var others = List.of(set(plane, "allay_gazebo"), set(plane, "hanging_windmill"));
        var placement = new RadialSpreadPlacement(new Vec3i(8, 0, 8), FrequencyReductionMethod.DEFAULT, 1, 77, Optional.empty(), 6, 2, 0, 1_000_000,
            others.stream().map(other -> new ExclusionZone(other, 3)).toList());
        int kept = count((x, z) -> {
            if (!placement.isStructureChunk(state, x, z)) return false;
            for (var other : others) helper.assertTrue(!state.hasStructureChunkInRange(other, x, z, 3), "em " + x + ", " + z + ", perto de " + other.getRegisteredName());
            return true;
        });
        helper.assertTrue(kept > 100, "só " + kept);
        helper.succeed();
    }

    /** Nos dados de verdade: cada conjunto novo fica longe de todos os que vêm antes dele. */
    @GameTest
    public void conjuntosNovosEvitamOsAnteriores(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var state = state(plane, 5);
        var before = new java.util.ArrayList<>(List.of("forgotten_observatory", "broken_dial", "paralysis_crypt", "inverted_pendulum_tower", "allay_gazebo", "hanging_windmill"));
        for (String id : List.of("wardrobe_manor", "dawn_tower", "false_clearing", "sand_castle", "still_cathedral", "mirror_house", "dream_medium", "nightmare_medium", "dream_small", "nightmare_small")) {
            var placement = set(plane, id).value().placement();
            int kept = count((x, z) -> {
                if (!placement.isStructureChunk(state, x, z)) return false;
                for (String other : before) helper.assertTrue(!state.hasStructureChunkInRange(set(plane, other), x, z, 3), id + " perto de " + other + " em " + x + ", " + z);
                helper.assertTrue(!id.equals("dream_small") || Math.hypot(x * 16 + 8, z * 16 + 8) >= 240, "Insone perto do centro: " + x + ", " + z);
                return true;
            });
            helper.assertTrue(kept > (id.equals("wardrobe_manor") || id.equals("dawn_tower") || id.equals("false_clearing") || id.equals("sand_castle") || id.equals("still_cathedral") || id.equals("mirror_house") ? 15 : 50), id + ": só " + kept);
            before.add(id);
        }
        helper.succeed();
    }

    /** Dois mundos inteiros, até 2.000 blocos: nenhuma caixa nova cruza outra, e nenhum Insone de cercado mora perto do centro. */
    @GameTest(maxTicks = 400)
    public void semSobrepor(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var fresh = java.util.Set.of("wardrobe_manor", "dawn_tower", "false_clearing", "sand_castle", "still_cathedral", "mirror_house", "dream_medium", "nightmare_medium", "dream_small", "nightmare_small");
        for (long seed : new long[] {11, 22}) {
            var state = state(plane, seed);
            var random = StructureSite.randomState(plane, seed);
            var boxes = new java.util.LinkedHashMap<BoundingBox, String>();
            for (String id : List.of("forgotten_observatory", "broken_dial", "paralysis_crypt", "inverted_pendulum_tower", "allay_gazebo", "hanging_windmill", "wardrobe_manor", "dawn_tower", "false_clearing", "sand_castle", "still_cathedral", "mirror_house", "dream_medium", "nightmare_medium", "dream_small", "nightmare_small")) {
                var set = set(plane, id).value();
                int built = 0;
                for (int x = -125; x <= 125; x++) for (int z = -125; z <= 125; z++) {
                    if (!set.placement().isStructureChunk(state, x, z)) continue;
                    for (var entry : set.structures()) {
                        String name = entry.structure().unwrapKey().orElseThrow().identifier().toString();
                        var start = StructureSite.start(plane, name, random, seed, new ChunkPos(x, z));
                        if (start == null) continue;
                        var box = start.getBoundingBox();
                        built++;
                        if (fresh.contains(id)) boxes.forEach((other, which) -> helper.assertTrue(box.maxX() < other.minX() || other.maxX() < box.minX() || box.maxZ() < other.minZ() || other.maxZ() < box.minZ(), name + " sobre " + which + " em " + box));
                        helper.assertTrue(!name.endsWith("empty_pen") || Math.hypot(box.getCenter().getX(), box.getCenter().getZ()) >= 200, "cercado perto do centro: " + box);
                        boxes.put(box, name);
                        break;
                    }
                }
                helper.assertTrue(built > 0, "nenhum " + id + " no mundo " + seed);
            }
        }
        helper.succeed();
    }

    /** Sem os campos novos, vale como antes. */
    @GameTest
    public void semLista(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var ops = plane.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var bare = StructurePlacement.CODEC.parse(ops, JsonParser.parseString("{'type': 'somnium_insomnia_plane:radial_spread', 'salt': 77, 'spacing': 24, 'separation': 8}")).getOrThrow();
        var state = state(plane, 5);
        helper.assertTrue(bare.isStructureChunk(state, 0, 0) || count((x, z) -> Math.abs(x) < 24 && Math.abs(z) < 24 && bare.isStructureChunk(state, x, z)) > 0, "nada perto do centro");
        var observatory = set(plane, "forgotten_observatory").value().placement();
        var written = StructurePlacement.CODEC.encodeStart(ops, observatory).getOrThrow();
        helper.assertTrue(observatory instanceof RadialSpreadPlacement && !written.toString().contains("avoid") && written.toString().contains("1176"), "Observatório: " + written);
        helper.succeed();
    }
}
