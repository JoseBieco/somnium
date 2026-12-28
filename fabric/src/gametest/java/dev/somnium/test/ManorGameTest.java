package dev.somnium.test;

import java.util.List;
import java.util.Set;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import dev.somnium.worldgen.structure.ManorStructure;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** O Casarão dos Armários, nas medidas de docs/ferramentas/casarao.py. */
public class ManorGameTest {
    private static final String ID = "wardrobe_manor";
    /** Onde se tem de chegar a pé, na ordem do caminho. */
    private static final List<Spot> PATH = List.of(new Spot("alpendre", 31, 1, 40), new Spot("hall", 31, 1, 30), new Spot("jantar", 11, 1, 28), new Spot("cozinha", 5, 1, 32), new Spot("biblioteca", 23, 1, 11),
        new Spot("patamar", 29, 5, 18), new Spot("mezanino", 22, 8, 17), new Spot("corredor", 13, 8, 28), new Spot("começo da galeria", 13, 8, 39), new Spot("varanda", 31, 19, 40), new Spot("Quarto", 24, 19, 24),
        new Spot("sótão", 14, 34, 23), new Spot("alto da torre", 42, 22, 36));

    private record Spot(String name, int x, int y, int z) {}

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation door) {
        return new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(ManorStructure.pieces(plane.getStructureTemplateManager(), center, door)));
    }

    private static ManorIslandPiece island(StructureStart start) { return (ManorIslandPiece) start.getPieces().getFirst(); }

    private static BlockPos at(StructureStart start, int x, int y, int z) { return ManorStructure.at(island(start).center(), island(start).door(), x, y, z); }

    /** Da ponta da trilha até o Quarto, nos quatro giros e com os chunks fora de ordem, sem quebrar nem pôr bloco. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (int i = 0; i < 4; i++) {
            var start = fake(plane, new BlockPos(9000 + i * 160, 100, -3000), Rotation.values()[i]);
            var chunks = StructureSite.chunks(start);
            for (var chunk : i % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, start, chunk);
            Set<BlockPos> walked = StructureSite.walk(plane, at(start, 31, 1, 66), start.getBoundingBox());
            var missed = PATH.stream().filter(spot -> !walked.contains(at(start, spot.x, spot.y, spot.z))).map(Spot::name).toList();
            helper.assertTrue(missed.isEmpty(), Rotation.values()[i] + ": não se chega a " + missed + ", de " + walked.size() + " lugares");
            var music = StructureSite.find(plane, start, SomniumBlocks.MUSIC_BOX);
            helper.assertTrue(music.size() == 1 && StructureSite.reaches(walked, music.getFirst()), "caixa de música: " + music);
            // O corredor é a única subida: com a porta dele tapada, não há Quarto nem varanda.
            for (int x = 12; x <= 14; x++) for (int y = 8; y <= 11; y++) plane.setBlock(at(start, x, y, 37), Blocks.BARRIER.defaultBlockState(), 2);
            var shortcut = StructureSite.walk(plane, at(start, 31, 1, 66), start.getBoundingBox());
            helper.assertTrue(!shortcut.contains(at(start, 24, 19, 24)) && !shortcut.contains(at(start, 31, 19, 40)), Rotation.values()[i] + ": há um atalho até o Quarto");
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** O corredor: doze armários inquietos, dois com visita e um Rastejante solto. No jardim, uma Sentinela. */
    @GameTest(maxTicks = 100)
    public void conteudo(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(9000, 100, -3400), Rotation.CLOCKWISE_90);
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        int restless = 0, guests = 0, dark = 0;
        var chests = new java.util.TreeSet<String>();
        for (BlockPos pos : BlockPos.betweenClosed(at(start, 0, 0, 0), at(start, 47, 45, 67))) {
            var entity = plane.getBlockEntity(pos);
            if (entity instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box && box.getLootTable() != null) chests.add(box.getLootTable().identifier().getPath());
            if (entity instanceof dev.somnium.block.FurnitureBlockEntity furniture && furniture.isRestless()) {
                restless++;
                if (furniture.saveCustomOnly(plane.registryAccess()).getBooleanOr("guest", false)) guests++;
                if (pos.getY() == at(start, 0, 8, 0).getY() && plane.getBlockState(pos).getValue(dev.somnium.block.WardrobeBlock.OPEN) == 0) dark++;
            }
        }
        var box = net.minecraft.world.phys.AABB.encapsulatingFullBlocks(at(start, 0, 0, 0), at(start, 47, 45, 67));
        NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        var mobs = plane.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).stream().map(mob -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath()).sorted().toList();
        plane.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        StructureSite.release(plane, start);
        helper.assertTrue(restless == 12 && guests == 2 && dark == 12, "inquietos " + restless + ", com visita " + guests + ", fechados " + dark);
        helper.assertTrue(chests.containsAll(List.of("chests/manor_attic", "chests/manor_common", "chests/manor_library", "chests/manor_wardrobe")), "baús " + chests);
        helper.assertTrue(mobs.equals(List.of("crawling_phantom", "paralysis_sentinel", "patched_bear")), "criaturas " + mobs);
        helper.succeed();
    }

    /** No relevo de verdade: a casa inteira, sem terra nem árvore dentro, e com chão sob ela. */
    @GameTest(maxTicks = 400)
    public void nemCortadaNemSoterrada(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            for (int x = 9; x <= 39; x++) for (int z = 7; z <= 37; z++) {
                helper.assertTrue(plane.getBlockState(at(start, x, -1, z)).isSolid(), "vão sob a casa em " + x + ", " + z);
                for (int y = 1; y < 34; y++) {
                    var state = plane.getBlockState(at(start, x, y, z));
                    helper.assertTrue(!state.is(SomniumBlocks.INSOMNIA_STONE) && !state.is(SomniumBlocks.PARALYSIS_LOG) && !state.is(SomniumBlocks.PARALYSIS_BRANCH), state + " dentro da casa em " + x + ", " + y + ", " + z);
                }
            }
            helper.assertTrue(StructureSite.walk(plane, at(start, 31, 1, 66), start.getBoundingBox()).contains(at(start, 24, 19, 24)), "não se chega ao Quarto em " + start.getBoundingBox());
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis mundos: até o Casarão mais próximo, a partir de vários lugares do Plano. */
    @GameTest(maxTicks = 400)
    public void distancia(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var set = SpacingGameTest.set(plane, ID).value();
        var nearest = new java.util.ArrayList<Double>();
        int around = 0, above = 0, level = 0;
        for (long seed = 1; seed <= 6; seed++) {
            var state = SpacingGameTest.state(plane, seed);
            var random = StructureSite.randomState(plane, seed);
            var found = new java.util.ArrayList<BlockPos>();
            for (int x = -190; x <= 190; x++) for (int z = -190; z <= 190; z++) {
                if (!set.placement().isStructureChunk(state, x, z)) continue;
                var start = StructureSite.start(plane, ID, random, seed, new ChunkPos(x, z));
                if (start == null) continue;
                BlockPos at = island(start).center();
                found.add(at);
                if (x % 4 == 0) for (int i = 0; i < 16; i++) {
                    int y = plane.getChunkSource().getGenerator().getFirstOccupiedHeight(at.getX() + (int) (44 * Math.cos(i * Math.PI / 8)), at.getZ() + (int) (44 * Math.sin(i * Math.PI / 8)), Heightmap.Types.WORLD_SURFACE_WG, plane, random);
                    around++;
                    if (y > at.getY() + 16) above++;
                    else if (y >= at.getY() - 16) level++;
                }
            }
            helper.assertTrue(found.stream().allMatch(at -> Math.hypot(at.getX(), at.getZ()) >= 780), "perto do centro no mundo " + seed);
            for (int x = -1600; x <= 1600; x += 400) for (int z = -1600; z <= 1600; z += 400) {
                int fromX = x, fromZ = z;
                nearest.add(found.stream().mapToDouble(at -> Math.hypot(at.getX() - fromX, at.getZ() - fromZ)).min().orElse(9999));
            }
        }
        double[] sorted = nearest.stream().mapToDouble(d -> d).sorted().toArray();
        System.out.println("MEDE casarao: mediana " + (int) sorted[sorted.length / 2] + ", pior " + (int) sorted[sorted.length - 1] + ", melhor " + (int) sorted[0]);
        System.out.println("MEDE volta do casarao: no nível " + 100 * level / around + "%, acima " + 100 * above / around + "%, de " + around);
        helper.assertTrue(level * 100 > around * 65 && above * 100 < around * 3, "a casa nasce num poço ou num pico: " + level + " no nível e " + above + " acima, de " + around);
        helper.assertTrue(sorted[sorted.length / 2] > 600 && sorted[sorted.length / 2] < 1100, "mediana " + sorted[sorted.length / 2]);
        helper.succeed();
    }
}
