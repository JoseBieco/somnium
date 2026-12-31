package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.somnium.boss.waker.DawnHubBlockEntity;
import dev.somnium.boss.waker.TowerLayout;
import dev.somnium.entity.TowerPendulum;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.worldgen.structure.DawnTowerStructure;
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

/** A Torre da Alvorada, nas medidas de docs/ferramentas/torre.py: x e z a partir do eixo, y do piso do térreo. */
public class DawnTowerGameTest {
    private static final String ID = "dawn_tower";
    private static final int ARENA = 50;
    private static final List<Spot> PATH = List.of(new Spot("Relojoaria", 0, 1, 9), new Spot("fundo do poço", 3, 13, 3), new Spot("ponte", 0, 21, 0), new Spot("sacada", 12, 24, 0), new Spot("Casa de máquinas", -4, 39, 0), new Spot("mirante", 0, 51, 5), new Spot("fundo do torreão", 0, 1, -15));

    private record Spot(String name, int x, int y, int z) {}

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation door) {
        return new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(DawnTowerStructure.tower(plane.getStructureTemplateManager(), center, door)));
    }

    private static BlockPos at(StructureStart start, int x, int y, int z) {
        var island = (ManorIslandPiece) start.getPieces().getFirst();
        return island.center().offset(new BlockPos(x, y, z).rotate(island.door()));
    }

    /** Da ponta da trilha até o mirante, nos quatro giros e com os chunks fora de ordem, sem quebrar nem pôr bloco. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (int i = 0; i < 4; i++) {
            var start = fake(plane, new BlockPos(12000 + i * 160, 100, -3000), Rotation.values()[i]);
            var chunks = StructureSite.chunks(start);
            for (var chunk : i % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, start, chunk);
            Set<BlockPos> walked = StructureSite.walk(plane, at(start, 0, 1, 23), start.getBoundingBox());
            var missed = PATH.stream().filter(spot -> !walked.contains(at(start, spot.x, spot.y, spot.z))).map(Spot::name).toList();
            var hub = StructureSite.find(plane, start, SomniumBlocks.DAWN_HUB);
            boolean owner = hub.equals(List.of(at(start, 0, ARENA, 0))) && plane.getBlockEntity(hub.getFirst()) instanceof DawnHubBlockEntity box
                && plane.getBlockState(TowerLayout.at(hub.getFirst(), box.facing(), TowerLayout.BED)).is(SomniumBlocks.NIGHTMARE_BED) && TowerLayout.at(hub.getFirst(), box.facing(), TowerLayout.SHAFT).equals(at(start, 0, 0, -15));
            var pendulums = StructureSite.entities(plane, start, TowerPendulum.class);
            int gears = StructureSite.entities(plane, start, dev.somnium.entity.TowerGear.class).size(), allays = StructureSite.entities(plane, start, dev.somnium.entity.CloudAllay.class).size(), clocks = StructureSite.find(plane, start, SomniumBlocks.CLOCK_FACE).size();
            BlockPos chest = at(start, 0, ARENA + 1, 13);
            boolean prize = plane.getBlockState(chest).is(SomniumBlocks.DAWN_CHEST) && chest.relative(plane.getBlockState(chest).getValue(dev.somnium.block.DawnChestBlock.FACING), 13).below().equals(at(start, 0, ARENA, 0));
            StructureSite.release(plane, start);
            helper.assertTrue(gears >= 7 && allays == 2 && clocks >= 9 && prize, Rotation.values()[i] + ": engrenagens " + gears + ", Allays " + allays + ", mostradores " + clocks + ", baú virado para o miolo " + prize);
            helper.assertTrue(missed.isEmpty(), Rotation.values()[i] + ": não se chega a " + missed + ", de " + walked.size() + " lugares");
            helper.assertTrue(owner, Rotation.values()[i] + ": miolo em " + hub + ", ou a Cama e o torreão fora do lugar");
            helper.assertTrue(pendulums.size() == 1 && Math.abs(pendulums.getFirst().side().dot(Vec3.atLowerCornerOf(at(start, 1, 0, 0).subtract(at(start, 0, 0, 0))))) > 0.9, Rotation.values()[i] + ": pêndulo " + pendulums.size() + ", para o lado errado");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void nemCortadaNemSoterrada(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
                if (Math.hypot(x, z) > 14) continue;
                helper.assertTrue(plane.getBlockState(at(start, x, -1, z)).isSolid(), "vão sob a torre em " + x + ", " + z);
                for (int y = 1; y < 56; y++) {
                    var state = plane.getBlockState(at(start, x, y, z));
                    helper.assertTrue(!state.is(SomniumBlocks.DREAM_STONE) && !state.is(SomniumBlocks.DREAM_DIRT) && !state.is(SomniumBlocks.DREAM_LOG) && !state.is(SomniumBlocks.DREAM_LEAVES), state + " dentro da torre em " + x + ", " + y + ", " + z);
                }
            }
            helper.assertTrue(StructureSite.walk(plane, at(start, 0, 1, 23), start.getBoundingBox()).contains(at(start, 0, 51, 5)), "não se chega ao mirante em " + start.getBoundingBox());
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis mundos: até a Torre mais próxima, a partir de vários lugares do Plano. */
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
                    int y = plane.getChunkSource().getGenerator().getFirstOccupiedHeight(at.getX() + (int) (40 * Math.cos(i * Math.PI / 8)), at.getZ() + (int) (40 * Math.sin(i * Math.PI / 8)), Heightmap.Types.WORLD_SURFACE_WG, plane, random);
                    around++;
                    if (y > at.getY() + 16) above++;
                    else if (y >= at.getY() - 16) level++;
                }
            }
            helper.assertTrue(found.stream().allMatch(at -> Math.hypot(at.getX(), at.getZ()) >= 280), "perto do centro no mundo " + seed);
            for (int x = -1200; x <= 1200; x += 400) for (int z = -1200; z <= 1200; z += 400) {
                int fromX = x, fromZ = z;
                nearest.add(found.stream().mapToDouble(at -> Math.hypot(at.getX() - fromX, at.getZ() - fromZ)).min().orElse(9999));
            }
        }
        double[] sorted = nearest.stream().mapToDouble(d -> d).sorted().toArray();
        System.out.println("MEDE torre: mediana " + (int) sorted[sorted.length / 2] + ", pior " + (int) sorted[sorted.length - 1] + ", melhor " + (int) sorted[0]);
        System.out.println("MEDE volta da torre: no nível " + 100 * level / around + "%, acima " + 100 * above / around + "%, de " + around);
        helper.assertTrue(level * 100 > around * 60 && above * 100 < around * 5, "a torre nasce num poço ou num pico: " + level + " no nível e " + above + " acima, de " + around);
        helper.assertTrue(sorted[sorted.length / 2] <= 700, "mediana " + sorted[sorted.length / 2]);
        helper.succeed();
    }

    /** Quem está na ponte quando ele passa vai para o lado, sem se ferir. */
    @GameTest(maxTicks = 200)
    public void penduloEmpurra(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 500);
        var pendulum = new TowerPendulum(dev.somnium.registry.SomniumEntities.TOWER_PENDULUM, arena.level());
        pendulum.setPos(arena.at(0, 1 + TowerPendulum.LENGTH + TowerPendulum.BOB + 0.1, 0));
        arena.level().addFreshEntity(pendulum);
        var ram = arena.spawn(dev.somnium.registry.SomniumEntities.MIST_RAM, 0, 1, 0);
        ram.removeAllGoals(goal -> true);
        Vec3 from = ram.position();
        WeaverGameTest.ticks(helper, now -> {
            if (now < 100) return;
            Vec3 moved = ram.position().subtract(from);
            boolean whole = ram.getHealth() == ram.getMaxHealth();
            var near = arena.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, ram.getBoundingBox().inflate(32)).stream().map(mob -> mob.getType().toShortString()).toList();
            arena.close();
            helper.assertTrue(Math.abs(moved.x) > 2 && Math.abs(moved.z) < 1 && whole, "foi para " + moved + ", vida " + ram.getHealth() + ", dano " + ram.getLastDamageSource() + ", por perto " + near);
            helper.succeed();
        });
    }

    /** Onde quer que ele apanhe alguém, não o ergue a ponto de a queda ferir. */
    @GameTest(maxTicks = 200)
    public void penduloNaoErgue(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 889);
        var pendulum = new TowerPendulum(dev.somnium.registry.SomniumEntities.TOWER_PENDULUM, arena.level());
        pendulum.setPos(arena.at(0, 1 + TowerPendulum.LENGTH + TowerPendulum.BOB + 0.1, 0));
        arena.level().addFreshEntity(pendulum);
        var rams = new java.util.ArrayList<dev.somnium.entity.MistRam>();
        for (double x = -4; x <= 4; x++) {
            var ram = arena.spawn(dev.somnium.registry.SomniumEntities.MIST_RAM, x, 1, 0);
            ram.removeAllGoals(goal -> true);
            rams.add(ram);
        }
        double[] top = {0};
        WeaverGameTest.ticks(helper, now -> {
            for (var ram : rams) top[0] = Math.max(top[0], ram.getY() - arena.at(0, 1, 0).y);
            if (now < 100) return;
            var life = rams.stream().map(ram -> ram.getHealth()).toList();
            arena.close();
            helper.assertTrue(top[0] < 1.5 && life.stream().allMatch(health -> health == 8), "subiu " + top[0] + ", vidas " + life);
            helper.succeed();
        });
    }

    /** O elevador só existe depois que alguém chega lá em cima, e vai do térreo ao mirante. */
    @GameTest(maxTicks = 500)
    public void elevador(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(12000, 100, -3500), Rotation.CLOCKWISE_90);
        for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
        NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var ram = new net.minecraft.world.entity.Mob[1];
        int[] before = {-1};
        double[] top = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 10) {
                before[0] = StructureSite.entities(plane, start, Updraft.class).size();
                Vec3 up = Vec3.atBottomCenterOf(at(start, 0, 51, 6));
                player.teleportTo(plane, up.x, up.y, up.z, Set.of(), 0, 0, true);
            }
            if (now == 20) {
                ram[0] = dev.somnium.registry.SomniumEntities.MIST_RAM.create(plane, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                ram[0].removeAllGoals(goal -> true);
                ram[0].setPos(Vec3.atBottomCenterOf(at(start, 0, 1, -15)));
                plane.addFreshEntity(ram[0]);
            }
            if (now > 20) top[0] = Math.max(top[0], ram[0].getY() - at(start, 0, 0, 0).getY());
            if (now < 260) return;
            int drafts = StructureSite.entities(plane, start, Updraft.class).size();
            TestPlayers.leave(player);
            StructureSite.release(plane, start);
            helper.assertTrue(before[0] == 0 && drafts == 3 && top[0] > ARENA + 1, before[0] + " colunas antes, " + drafts + " depois; subiu até " + top[0]);
            helper.succeed();
        });
    }
}
