package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.somnium.block.HousePropBlock;
import dev.somnium.block.LakeMirrorBlock;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import dev.somnium.worldgen.structure.MirrorHouseStructure;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.Vec3;

/** A Casa do Lago, nas medidas de docs/ferramentas/casa_do_lago.py: x e z a partir do meio da casa, y do espelho do lago. */
public class MirrorHouseGameTest {
    private static final String ID = "mirror_house";
    private static final int LAKE_Z = 3, RIM = 29, TOP = 30;
    private static final BlockPos SHORE = new BlockPos(0, 3, 33), LADDER = new BlockPos(5, 0, 17);
    private static final List<Spot> PATH = List.of(new Spot("varanda", 0, 5, 20), new Spot("sala de cima", 0, 5, 4), new Spot("quarto de cima", 0, 12, -8), new Spot("baú de cima", 7, 12, -12), new Spot("baú de baixo", -7, -16, -12), new Spot("saleta de cima", 0, 12, 15), new Spot("sótão alto", 0, 18, 0), new Spot("avesso do convés", 0, -3, 0), new Spot("varanda de baixo", 0, -10, 19), new Spot("Sala do Espelho", 0, -10, 11), new Spot("sótão de baixo", 0, -16, 0));

    private record Spot(String name, int x, int y, int z) {}

    private static StructureStart fake(ServerLevel plane, BlockPos center, Rotation door) {
        var start = new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(MirrorHouseStructure.house(plane.getStructureTemplateManager(), center, door)));
        var chunks = StructureSite.chunks(start);
        for (var chunk : door.ordinal() % 2 == 0 ? chunks : chunks.reversed()) StructureSite.place(plane, start, chunk);
        return start;
    }

    private static BlockPos at(StructureStart start, int x, int y, int z) {
        var island = (ManorIslandPiece) start.getPieces().getFirst();
        return MirrorHouseStructure.at(island.center(), island.door(), x, y, z);
    }

    private static List<String> missed(ServerLevel plane, StructureStart start) {
        Set<BlockPos> walked = StructureSite.walk(plane, at(start, SHORE.getX(), SHORE.getY(), SHORE.getZ()), start.getBoundingBox());
        return PATH.stream().filter(spot -> !walked.contains(at(start, spot.x, spot.y, spot.z))).map(Spot::name).toList();
    }

    /** Da margem à Sala do Espelho e aos sótãos, nos quatro giros, sem quebrar nem pôr bloco. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (int i = 0; i < 4; i++) {
            var start = fake(plane, new BlockPos(14000 + i * 200, 110, -6200), Rotation.values()[i]);
            var missed = missed(plane, start);
            var hub = StructureSite.find(plane, start, SomniumBlocks.MIRROR_HUB);
            StructureSite.release(plane, start);
            helper.assertTrue(missed.isEmpty(), Rotation.values()[i] + ": não se chega a " + missed);
            helper.assertTrue(hub.size() == 1 && hub.getFirst().getY() < at(start, 0, 0, 0).getY(), "fecho em " + hub);
        }
        helper.succeed();
    }

    /** Bloco a bloco, o que existe em cima existe embaixo; fora a água, o vidro da moldura e o alçapão do sótão alto. */
    @GameTest(maxTicks = 400)
    public void reflexo(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(14000, 110, -6500), Rotation.NONE);
        var odd = new ArrayList<String>();
        var changed = new java.util.TreeSet<String>();
        int chests = 0;
        for (int x = -RIM; x <= RIM; x++) for (int z = LAKE_Z - RIM; z <= LAKE_Z + RIM; z++) for (int y = 1; y <= TOP && Math.hypot(x, z - LAKE_Z) <= RIM; y++) {
            var up = plane.getBlockState(at(start, x, y, z));
            var down = plane.getBlockState(at(start, x, -y, z));
            boolean stairs = !(up.getBlock() instanceof StairBlock) || down.getBlock() instanceof StairBlock && up.getValue(StairBlock.HALF) != down.getValue(StairBlock.HALF) && up.getValue(StairBlock.FACING) == down.getValue(StairBlock.FACING);
            boolean empty = up.isAir() || up.is(net.minecraft.world.level.block.Blocks.WATER) || up.is(net.minecraft.world.level.block.Blocks.LILY_PAD), hollow = down.isAir() || down.is(SomniumBlocks.MIRROR_PANE);
            if (up.is(SomniumBlocks.HOUSE_PROP) && down.is(SomniumBlocks.HOUSE_PROP)) {
                var above = up.getValue(HousePropBlock.PROP);
                var below = down.getValue(HousePropBlock.PROP);
                if (above != below) changed.add(above.getSerializedName() + " e " + below.getSerializedName());
                if (up.getValue(HousePropBlock.HALF) == down.getValue(HousePropBlock.HALF) || up.getValue(HousePropBlock.FACING) != down.getValue(HousePropBlock.FACING)) odd.add("virado: " + up + " e " + down);
            }
            if (up.is(net.minecraft.world.level.block.Blocks.CHEST) || down.is(net.minecraft.world.level.block.Blocks.CHEST)) {
                chests++;
                continue;
            }
            if ((empty != hollow || !stairs) && !(x == LADDER.getX() && z == LADDER.getZ() && y == 17)) odd.add(x + ", " + y + ", " + z + ": " + up + " e " + down);
        }
        StructureSite.release(plane, start);
        helper.assertTrue(odd.isEmpty(), odd.size() + " diferenças: " + odd.stream().limit(5).toList());
        helper.assertTrue(changed.toString().equals("[chair e fallen_chair, made_bed e slept_bed, set_place e used_place]") && chests == 2, "mudou " + changed + ", baús " + chests);
        helper.succeed();
    }

    /** Quem afunda sob o convés sai em pé do outro lado, sem se ferir; fora dele o fundo segura. A água não vaza. */
    @GameTest(maxTicks = 500)
    public void mergulho(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var start = fake(plane, new BlockPos(14300, 110, -6500), Rotation.CLOCKWISE_90);
        NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
        var divers = new ArrayList<net.minecraft.world.entity.Mob>();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 10) for (int x : new int[] {2, 22}) {
                var diver = SomniumEntities.MIST_RAM.create(plane, EntitySpawnReason.COMMAND);
                diver.removeAllGoals(goal -> true);
                diver.setPos(Vec3.atBottomCenterOf(at(start, x, 1, 0)));
                plane.addFreshEntity(diver);
                divers.add(diver);
            }
            if (now > 10) for (var diver : divers) if (diver.isInWater()) diver.setDeltaMovement(0, -0.3, 0);
            if (now != 200) return;
            int mirror = at(start, 0, 0, 0).getY();
            double under = divers.get(0).getY() - mirror, aside = divers.get(1).getY() - mirror;
            float health = divers.get(0).getHealth(), whole = divers.get(0).getMaxHealth();
            divers.forEach(net.minecraft.world.entity.Entity::discard);
            int dry = 0, wet = 0;
            for (int x = -RIM; x <= RIM; x++) for (int z = LAKE_Z - RIM; z <= LAKE_Z + RIM; z++) {
                for (int y = -6; y <= 0; y++) if (!plane.getFluidState(at(start, x, y, z)).isEmpty()) wet++;
                if (Math.hypot(x, z - LAKE_Z) < 26 && plane.getBlockState(at(start, x, 0, z)).is(SomniumBlocks.LAKE_MIRROR) && !plane.getFluidState(at(start, x, 2, z)).is(FluidTags.WATER)) dry++;
            }
            boolean open = !plane.getBlockState(at(start, 2, 0, 0)).getValue(LakeMirrorBlock.SOLID);
            StructureSite.release(plane, start);
            helper.assertTrue(open && Math.abs(under + 3) < 0.1 && Math.abs(aside - 1) < 0.1 && health == whole, "sob o convés parou em " + under + ", fora em " + aside + ", vida " + health + " de " + whole);
            helper.assertTrue(dry == 0 && wet == 0, "lago seco em " + dry + " e vazando em " + wet);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void nemCortadaNemSoterrada(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 3)) {
            var missed = missed(plane, start);
            int buried = 0;
            for (int i = 0; i < 64; i++) for (int y = -28; y <= 28; y++) {
                int x = (int) Math.round(26 * Math.cos(i * Math.PI / 32)), z = LAKE_Z + (int) Math.round(26 * Math.sin(i * Math.PI / 32));
                if (Math.abs(y) > 5 && !plane.getBlockState(at(start, x, y, z)).isAir()) buried++;
            }
            StructureSite.release(plane, start);
            helper.assertTrue(missed.isEmpty() && buried == 0, "não se chega a " + missed + "; " + buried + " blocos do relevo em volta, em " + start.getBoundingBox());
        }
        helper.succeed();
    }

    /** Seis mundos: até a Casa do Lago mais próxima, a partir de vários lugares do Plano. */
    @GameTest(maxTicks = 400)
    public void distancia(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var set = SpacingGameTest.set(plane, ID).value();
        var nearest = new ArrayList<Double>();
        int around = 0, above = 0, level = 0, sites = 0, houses = 0;
        for (long seed = 1; seed <= 6; seed++) {
            var state = SpacingGameTest.state(plane, seed);
            var random = StructureSite.randomState(plane, seed);
            var found = new ArrayList<BlockPos>();
            for (int x = -190; x <= 190; x++) for (int z = -190; z <= 190; z++) {
                if (!set.placement().isStructureChunk(state, x, z)) continue;
                sites++;
                var start = StructureSite.start(plane, ID, random, seed, new ChunkPos(x, z));
                if (start == null) continue;
                houses++;
                BlockPos at = at(start, 0, 2, LAKE_Z);
                found.add(at);
                for (int i = 0; i < 16; i++) {
                    int y = plane.getChunkSource().getGenerator().getFirstOccupiedHeight(at.getX() + (int) (48 * Math.cos(i * Math.PI / 8)), at.getZ() + (int) (48 * Math.sin(i * Math.PI / 8)), Heightmap.Types.WORLD_SURFACE_WG, plane, random);
                    around++;
                    if (y > at.getY() + 16) above++;
                    else if (y >= at.getY() - 16) level++;
                }
            }
            helper.assertTrue(found.stream().allMatch(at -> Math.hypot(at.getX(), at.getZ()) >= 550), "perto do centro no mundo " + seed);
            for (int x = -2000; x <= 2000; x += 400) for (int z = -2000; z <= 2000; z += 400) {
                int fromX = x, fromZ = z;
                nearest.add(found.stream().mapToDouble(at -> Math.hypot(at.getX() - fromX, at.getZ() - fromZ)).min().orElse(9999));
            }
        }
        double[] sorted = nearest.stream().mapToDouble(d -> d).sorted().toArray();
        System.out.println("MEDE casa: mediana " + (int) sorted[sorted.length / 2] + ", pior " + (int) sorted[sorted.length - 1] + ", melhor " + (int) sorted[0] + "; " + houses + " casas em " + sites + " pontos");
        System.out.println("MEDE volta da casa: no nível " + 100 * level / around + "%, acima " + 100 * above / around + "%, de " + around);
        helper.assertTrue(level * 100 > around * 45 && above * 100 < around * 10, "a casa nasce num poço ou num pico: " + level + " no nível e " + above + " acima, de " + around);
        helper.assertTrue(sorted[sorted.length / 2] <= 1200, "mediana " + sorted[sorted.length / 2]);
        helper.succeed();
    }
}
