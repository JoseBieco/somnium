package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.SandCastleStructure;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.Vec3;

/** O Castelo de Areia, nas medidas de docs/ferramentas/castelo.py: x e z a partir do meio do pátio, y do piso do térreo. */
public class SandCastleGameTest {
    private static final String ID = "sand_castle";
    private static final int YARD = 12;
    private static final List<Spot> PATH = List.of(new Spot("portão", 0, 1, 17), new Spot("Salão dos Baldes", -8, 1, 15), new Spot("dentro do balde", -14, 1, 12), new Spot("Galeria", -12, 1, -10), new Spot("Depósito", 2, 1, 0),
        new Spot("pé da concha", 0, 1, -24), new Spot("sacada", 0, 29, -22), new Spot("terraço", 0, 13, -18), new Spot("pátio", 0, 13, 5), new Spot("fim do atalho", 11, 1, -19), new Spot("alto do escorregador", 12, 13, -22), new Spot("meio do escorregador", 13, 7, -29));

    private record Spot(String name, int x, int y, int z) {}

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation door) {
        return new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(SandCastleStructure.castle(plane.getStructureTemplateManager(), center, door)));
    }

    private static BlockPos at(StructureStart start, int x, int y, int z) {
        var island = (ManorIslandPiece) start.getPieces().getFirst();
        return SandCastleStructure.at(island.center(), island.door(), x, y, z);
    }

    /** Da praia até o pátio, nos quatro giros e com os chunks fora de ordem, sem quebrar nem pôr bloco. E o pátio só se alcança pela sacada. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (int i = 0; i < 4; i++) {
            var start = fake(plane, new BlockPos(12000 + i * 200, 100, -5000), Rotation.values()[i]);
            var chunks = StructureSite.chunks(start);
            for (var chunk : i % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, start, chunk);
            Set<BlockPos> walked = StructureSite.walk(plane, at(start, 0, 1, 34), start.getBoundingBox());
            var missed = PATH.stream().filter(spot -> !walked.contains(at(start, spot.x, spot.y, spot.z))).map(Spot::name).toList();
            for (int x = -1; x <= 1; x++) for (int y = 29; y < 32; y++) plane.setBlockAndUpdate(at(start, x, y, -26), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            boolean skipped = StructureSite.walk(plane, at(start, 0, 1, 34), start.getBoundingBox()).contains(at(start, 0, 13, 5));
            var hub = StructureSite.find(plane, start, SomniumBlocks.SAND_HUB);
            boolean owner = hub.equals(List.of(at(start, 0, YARD + 1, 0))) && plane.getBlockEntity(hub.getFirst()) instanceof SandHubBlockEntity box && at(start, 0, YARD + 1, 0).relative(box.gate(), 18).equals(at(start, 0, YARD + 1, -18))
                && dev.somnium.boss.sandman.CourtLayout.fountains(hub.getFirst()).stream().allMatch(pos -> plane.getBlockState(pos).is(SomniumBlocks.SAND_FOUNTAIN));
            var hidden = StructureSite.find(plane, start, state -> state.is(net.minecraft.world.level.block.Blocks.CHEST) || state.is(SomniumBlocks.NIGHTMARE_BED)).stream().filter(pos -> !StructureSite.reaches(walked, pos)).toList();
            boolean pail = plane.getBlockState(at(start, 0, YARD + 1, dev.somnium.boss.sandman.CourtLayout.PAIL)).is(SomniumBlocks.SAND_PAIL);
            StructureSite.release(plane, start);
            helper.assertTrue(hidden.isEmpty() && pail, Rotation.values()[i] + ": não se alcança " + hidden + ", baldinho no lugar: " + pail);
            helper.assertTrue(missed.isEmpty(), Rotation.values()[i] + ": não se chega a " + missed + ", de " + walked.size() + " lugares");
            helper.assertTrue(!skipped, Rotation.values()[i] + ": dá para chegar ao pátio sem passar pela sacada");
            helper.assertTrue(owner, Rotation.values()[i] + ": Ampulheta em " + hub + ", ou o portão e as fontes fora do lugar");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void nemCortadoNemSoterrado(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            for (int x = -21; x <= 21; x++) for (int z = -40; z <= 20; z++) {
                helper.assertTrue(plane.getBlockState(at(start, x, -1, z)).isSolid(), "vão sob o castelo em " + x + ", " + z);
                for (int y = 1; y < 50; y++) {
                    var state = plane.getBlockState(at(start, x, y, z));
                    helper.assertTrue(!state.is(SomniumBlocks.DREAM_STONE) && !state.is(SomniumBlocks.DREAM_DIRT) && !state.is(SomniumBlocks.DREAM_LOG) && !state.is(SomniumBlocks.DREAM_LEAVES), state + " dentro do castelo em " + x + ", " + y + ", " + z);
                }
            }
            helper.assertTrue(StructureSite.walk(plane, at(start, 0, 1, 34), start.getBoundingBox()).contains(at(start, 0, 13, 5)), "não se chega ao pátio em " + start.getBoundingBox());
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis mundos: até o Castelo mais próximo, a partir de vários lugares do Plano. */
    @GameTest(maxTicks = 400)
    public void distancia(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var set = SpacingGameTest.set(plane, ID).value();
        var nearest = new ArrayList<Double>();
        int around = 0, above = 0, level = 0;
        for (long seed = 1; seed <= 6; seed++) {
            var state = SpacingGameTest.state(plane, seed);
            var random = StructureSite.randomState(plane, seed);
            var found = new ArrayList<BlockPos>();
            for (int x = -150; x <= 150; x++) for (int z = -150; z <= 150; z++) {
                if (!set.placement().isStructureChunk(state, x, z)) continue;
                var start = StructureSite.start(plane, ID, random, seed, new ChunkPos(x, z));
                if (start == null) continue;
                BlockPos at = at(start, 0, 0, 0);
                found.add(at);
                if (x % 4 == 0) for (int i = 0; i < 16; i++) {
                    int y = plane.getChunkSource().getGenerator().getFirstOccupiedHeight(at.getX() + (int) (52 * Math.cos(i * Math.PI / 8)), at.getZ() + (int) (52 * Math.sin(i * Math.PI / 8)), Heightmap.Types.WORLD_SURFACE_WG, plane, random);
                    around++;
                    if (y > at.getY() + 16) above++;
                    else if (y >= at.getY() - 16) level++;
                }
            }
            helper.assertTrue(found.stream().allMatch(at -> Math.hypot(at.getX(), at.getZ()) >= 330), "perto do centro no mundo " + seed);
            for (int x = -1200; x <= 1200; x += 400) for (int z = -1200; z <= 1200; z += 400) {
                int fromX = x, fromZ = z;
                nearest.add(found.stream().mapToDouble(at -> Math.hypot(at.getX() - fromX, at.getZ() - fromZ)).min().orElse(9999));
            }
        }
        double[] sorted = nearest.stream().mapToDouble(d -> d).sorted().toArray();
        System.out.println("MEDE castelo: mediana " + (int) sorted[sorted.length / 2] + ", pior " + (int) sorted[sorted.length - 1] + ", melhor " + (int) sorted[0]);
        System.out.println("MEDE volta do castelo: no nível " + 100 * level / around + "%, acima " + 100 * above / around + "%, de " + around);
        helper.assertTrue(level * 100 > around * 60 && above * 100 < around * 5, "o castelo nasce num poço ou num pico: " + level + " no nível e " + above + " acima, de " + around);
        helper.assertTrue(sorted[sorted.length / 2] <= 800, "mediana " + sorted[sorted.length / 2]);
        helper.succeed();
    }

    /** O atalho só existe depois que alguém pisa no pátio, e leva do corredor ao terraço. */
    @GameTest(maxTicks = 500)
    public void atalho(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(12000, 100, -5600), Rotation.CLOCKWISE_90);
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var ram = new net.minecraft.world.entity.Mob[1];
        int[] before = {-1};
        double[] top = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 10) {
                before[0] = StructureSite.entities(plane, start, Updraft.class).size();
                Vec3 up = Vec3.atBottomCenterOf(at(start, 0, YARD + 1, -10));
                player.teleportTo(plane, up.x, up.y, up.z, Set.of(), 0, 0, true);
            }
            if (now == 20) {
                ram[0] = dev.somnium.registry.SomniumEntities.MIST_RAM.create(plane, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                ram[0].removeAllGoals(goal -> true);
                ram[0].setPos(Vec3.atBottomCenterOf(at(start, 11, 1, -19)));
                plane.addFreshEntity(ram[0]);
            }
            if (now > 20) top[0] = Math.max(top[0], ram[0].getY() - at(start, 0, 0, 0).getY());
            if (now < 160) return;
            int drafts = StructureSite.entities(plane, start, Updraft.class).size();
            TestPlayers.leave(player);
            StructureSite.release(plane, start);
            helper.assertTrue(before[0] == 0 && drafts == 1 && top[0] > YARD + 1 && top[0] < YARD + 6, before[0] + " colunas antes, " + drafts + " depois; subiu até " + top[0]);
            helper.succeed();
        });
    }
}
