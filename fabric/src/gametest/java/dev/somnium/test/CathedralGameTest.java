package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.boss.watchmaker.RoseLayout;
import dev.somnium.boss.watchmaker.WatchHubBlockEntity;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.CathedralStructure;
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

/** A Catedral Parada, nas medidas de docs/ferramentas/catedral.py: x e z a partir do meio da ilha, y do piso da nave. */
public class CathedralGameTest {
    private static final String ID = "still_cathedral";
    private static final int ROSE = 34, ROSE_Z = -8;
    private static final List<Spot> PATH = List.of(new Spot("porta", 0, 1, 14), new Spot("altar", 0, 2, -21), new Spot("Cripta", 0, -6, -18), new Spot("Oficina", 18, 1, -6), new Spot("pé da torre", -17, 1, 8), new Spot("campanário", -19, 29, 8), new Spot("patamar", 0, 35, 10), new Spot("rosácea", 0, 35, 2), new Spot("pé do atalho", 7, 1, 10));
    /** O meio de cada destroço, na ordem da subida. */
    private static final int[][] STEPS = {{0, 2, -18}, {4, 3, -16}, {6, 4, -12}, {7, 5, -8}, {7, 6, -4}, {7, 7, 0}, {5, 8, 4}, {2, 9, 8}, {-2, 10, 8}, {-5, 11, 4}, {-6, 12, 0}, {-7, 13, -4}, {-7, 14, -8}, {-6, 15, -12}, {-4, 16, -16}, {0, 17, -18}, {4, 18, -16}, {6, 19, -12}, {7, 20, -8}, {7, 21, -4}, {7, 22, 0}, {5, 23, 4}, {2, 24, 8}, {-2, 25, 8}, {-5, 26, 4}, {-9, 27, 7}, {-18, 29, 17}, {-14, 30, 18}, {-10, 31, 18}, {-6, 32, 17}, {-3, 33, 14}};

    private record Spot(String name, int x, int y, int z) {}

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation door) {
        return new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(CathedralStructure.cathedral(plane.getStructureTemplateManager(), center, door)));
    }

    private static BlockPos at(StructureStart start, int x, int y, int z) {
        var island = (ManorIslandPiece) start.getPieces().getFirst();
        return CathedralStructure.at(island.center(), island.door(), x, y, z);
    }

    /** Do adro à rosácea nos quatro giros, saltando vãos de até 2 blocos, sem quebrar nem pôr bloco; e só pelo campanário. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (int i = 0; i < 4; i++) {
            var start = fake(plane, new BlockPos(14000 + i * 200, 100, -5000), Rotation.values()[i]);
            var chunks = StructureSite.chunks(start);
            for (var chunk : i % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, start, chunk);
            Set<BlockPos> walked = StructureSite.walk(plane, at(start, 0, 1, 28), start.getBoundingBox(), 2);
            var missed = new ArrayList<>(PATH.stream().filter(spot -> !walked.contains(at(start, spot.x, spot.y, spot.z))).map(Spot::name).toList());
            for (int[] step : STEPS) if (!walked.contains(at(start, step[0], step[1] + 1, step[2]))) missed.add("destroço " + step[1]);
            var falls = falls(plane, start);
            for (int x = -25; x <= -13; x++) for (int z = 2; z <= 14; z++) for (int y = 29; y < 33; y++) plane.setBlock(at(start, x, y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            boolean skipped = StructureSite.walk(plane, at(start, 0, 1, 28), start.getBoundingBox(), 2).contains(at(start, 0, 35, 2));
            var hub = StructureSite.find(plane, start, SomniumBlocks.WATCH_HUB);
            boolean owner = hub.equals(List.of(at(start, 0, ROSE + 1, ROSE_Z))) && plane.getBlockEntity(hub.getFirst()) instanceof WatchHubBlockEntity watch && at(start, 0, ROSE + 1, ROSE_Z + 5).equals(hub.getFirst().relative(watch.front(), 5)) && RoseLayout.shaft(hub.getFirst(), watch.front()).equals(at(start, 7, 0, 10));
            var hidden = StructureSite.find(plane, start, state -> state.is(net.minecraft.world.level.block.Blocks.CHEST) || state.is(SomniumBlocks.NIGHTMARE_BED)).stream().filter(pos -> !StructureSite.reaches(walked, pos)).toList();
            var full = StructureSite.find(plane, start, SomniumBlocks.TICKING_DRAWER).stream().filter(pos -> StructureSite.hasLoot(plane, pos, "still_cathedral_drawer")).toList();
            boolean robbed = full.size() == 6 && full.stream().allMatch(pos -> !plane.getBlockState(pos).getValue(dev.somnium.block.BedsideTableBlock.OPEN) && StructureSite.reaches(walked, pos));
            boolean chests = StructureSite.hasLoot(plane, at(start, 0, -6, -23), "still_cathedral_common") && StructureSite.hasLoot(plane, at(start, 12, 1, -11), "still_cathedral_rare");
            boolean drawer = plane.getBlockState(at(start, 0, ROSE + 1, ROSE_Z - RoseLayout.DRAWER)).is(SomniumBlocks.WATCH_DRAWER);
            int birds = StructureSite.entities(plane, start, dev.somnium.entity.Cuckoo.class).size(), specters = StructureSite.entities(plane, start, dev.somnium.entity.PendulumSpecter.class).size();
            StructureSite.release(plane, start);
            helper.assertTrue(hidden.isEmpty() && robbed && chests && drawer && birds == 3 && specters == 1, Rotation.values()[i] + ": escondidos " + hidden + ", gavetas cheias " + full.size() + " " + robbed + ", baús " + chests + ", gaveta do prêmio " + drawer + ", cucos " + birds + ", espectros " + specters);
            helper.assertTrue(missed.isEmpty(), Rotation.values()[i] + ": não se chega a " + missed + ", de " + walked.size() + " lugares");
            helper.assertTrue(falls.isEmpty(), Rotation.values()[i] + ": cai-se em chão duro em " + falls);
            helper.assertTrue(!skipped, Rotation.values()[i] + ": dá para chegar à rosácea sem passar pelo campanário");
            helper.assertTrue(owner, Rotation.values()[i] + ": relógio em " + hub + ", ou a frente e o atalho fora do lugar");
        }
        helper.succeed();
    }

    /** Onde quem escorrega de um destroço, com impulso de até 3 blocos, cairia mais de 3 sobre algo que não é Poeira. */
    private static List<String> falls(ServerLevel plane, StructureStart start) {
        var hard = new ArrayList<String>();
        for (int[] step : STEPS) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            int y = step[1] + 1;
            if (!open(plane, at(start, step[0] + dx, y, step[2] + dz)) || !open(plane, at(start, step[0] + dx, y + 1, step[2] + dz))) continue;
            while (y > -8 && open(plane, at(start, step[0] + dx, y - 1, step[2] + dz))) y--;
            if (step[1] + 1 - y > 3 && !plane.getBlockState(at(start, step[0] + dx, y - 1, step[2] + dz)).is(SomniumBlocks.SUSPENDED_DUST)) hard.add((step[0] + dx) + ", " + (y - 1) + ", " + (step[2] + dz));
        }
        return hard;
    }

    private static boolean open(ServerLevel plane, BlockPos pos) { return plane.getBlockState(pos).getCollisionShape(plane, pos).isEmpty(); }

    @GameTest
    public void poeiraApara(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) helper.setBlock(x, 1, z, SomniumBlocks.SUSPENDED_DUST);
        var ram = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, 2, 2, 2);
        float whole = ram.getHealth();
        ram.fallDistance = 40;
        SomniumBlocks.SUSPENDED_DUST.fallOn(helper.getLevel(), SomniumBlocks.SUSPENDED_DUST.defaultBlockState(), helper.absolutePos(new BlockPos(2, 1, 2)), ram, 40);
        helper.assertTrue(ram.getHealth() == whole, "feriu: " + ram.getHealth());
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void nemCortadaNemSoterrada(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            for (int x = -24; x <= 24; x++) for (int z = -26; z <= 24; z++) {
                helper.assertTrue(plane.getBlockState(at(start, x, -1, z)).isSolid() || Math.abs(x) <= 10 && z <= -3, "vão sob a catedral em " + x + ", " + z);
                for (int y = 1; y < 66; y++) helper.assertTrue(!plane.getBlockState(at(start, x, y, z)).is(SomniumBlocks.INSOMNIA_STONE), "pedra dentro da catedral em " + x + ", " + y + ", " + z);
            }
            helper.assertTrue(StructureSite.walk(plane, at(start, 0, 1, 28), start.getBoundingBox(), 2).contains(at(start, 0, 35, 2)), "não se chega à rosácea em " + start.getBoundingBox());
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis mundos: até o Catedral mais próxima, a partir de vários lugares do Abismo. */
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
            for (int x = -190; x <= 190; x++) for (int z = -190; z <= 190; z++) {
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
            helper.assertTrue(found.stream().allMatch(at -> Math.hypot(at.getX(), at.getZ()) >= 1050), "perto do centro no mundo " + seed);
            for (int x = -2000; x <= 2000; x += 400) for (int z = -2000; z <= 2000; z += 400) {
                if (!plane.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(random).getNoiseBiome(x >> 2, 25, z >> 2).is(Somnium.id("broken_clock_abyss"))) continue;
                int fromX = x, fromZ = z;
                nearest.add(found.stream().mapToDouble(at -> Math.hypot(at.getX() - fromX, at.getZ() - fromZ)).min().orElse(9999));
            }
        }
        double[] sorted = nearest.stream().mapToDouble(d -> d).sorted().toArray();
        System.out.println("MEDE catedral: mediana " + (int) sorted[sorted.length / 2] + ", pior " + (int) sorted[sorted.length - 1] + ", melhor " + (int) sorted[0]);
        System.out.println("MEDE volta da catedral: no nível " + 100 * level / around + "%, acima " + 100 * above / around + "%, de " + around);
        // O Abismo é quase todo vão: em volta, o que não está no nível é vazio.
        helper.assertTrue(level * 100 > around * 45 && above * 100 < around * 5, "a catedral nasce num poço ou num pico: " + level + " no nível e " + above + " acima, de " + around);
        helper.assertTrue(sorted[sorted.length / 2] <= 1000, "mediana " + sorted[sorted.length / 2]);
        helper.succeed();
    }

    /** O atalho só existe depois que alguém pisa na rosácea, e leva da nave ao patamar do portão. */
    @GameTest(maxTicks = 500)
    public void atalho(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(14000, 100, -5600), Rotation.CLOCKWISE_90);
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var ram = new net.minecraft.world.entity.Mob[1];
        int[] before = {-1};
        double[] top = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 10) {
                before[0] = StructureSite.entities(plane, start, Updraft.class).size();
                Vec3 up = Vec3.atBottomCenterOf(at(start, 0, ROSE + 1, 2));
                player.teleportTo(plane, up.x, up.y, up.z, Set.of(), 0, 0, true);
            }
            if (now == 20) {
                ram[0] = dev.somnium.registry.SomniumEntities.MIST_RAM.create(plane, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                ram[0].removeAllGoals(goal -> true);
                ram[0].setPos(Vec3.atBottomCenterOf(at(start, 7, 1, 10)));
                plane.addFreshEntity(ram[0]);
            }
            if (now > 20) top[0] = Math.max(top[0], ram[0].getY() - at(start, 0, 0, 0).getY());
            if (now < 220) return;
            int drafts = StructureSite.entities(plane, start, Updraft.class).size();
            TestPlayers.leave(player);
            StructureSite.release(plane, start);
            helper.assertTrue(before[0] == 0 && drafts == 2 && top[0] > ROSE + 1 && top[0] < ROSE + 7, before[0] + " colunas antes, " + drafts + " depois; subiu até " + top[0]);
            helper.succeed();
        });
    }
}
