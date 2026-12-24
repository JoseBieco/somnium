package dev.somnium.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.somnium.entity.BarkEye;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.Cuckoo;
import dev.somnium.entity.MistRam;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.entity.ParalysisSentinel.Guise;
import dev.somnium.entity.SleeplessRam;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Os lugares pequenos e médios da 1.1. O Labirinto tem a sua própria classe. */
public class PlacesGameTest {
    private static final int SETTLE = 40;

    private static List<StructureStart> build(GameTestHelper helper, String id, int index, int count) {
        return StructureSite.build(helper, id, StructureSite.plane(helper).getSeed(), index, count);
    }

    private static BlockPos loot(GameTestHelper helper, StructureStart start, String id, Block container) {
        var plane = StructureSite.plane(helper);
        var found = StructureSite.find(plane, start, container).stream().filter(pos -> StructureSite.hasLoot(plane, pos, id)).toList();
        helper.assertTrue(found.size() == 1, found.size() + " recipientes com o saque de " + id);
        return found.getFirst();
    }

    /** Tudo o que se alcança a pé, vindo de qualquer lado de fora. */
    private static Set<BlockPos> fromOutside(ServerLevel plane, StructureStart start) {
        BoundingBox box = start.getBoundingBox();
        var walked = new HashSet<BlockPos>();
        for (BlockPos from : StructureSite.around(plane, box, box.minY() + 1)) if (!walked.contains(from)) walked.addAll(StructureSite.walk(plane, from, box.inflatedBy(1)));
        return walked;
    }

    private static void reachable(GameTestHelper helper, List<StructureStart> all, String id, Block container) {
        for (var start : all) {
            BlockPos chest = loot(helper, start, id, container);
            helper.assertTrue(StructureSite.reaches(fromOutside(StructureSite.plane(helper), start), chest), "não se chega ao saque de " + id + " em " + start.getBoundingBox());
        }
    }

    /** Só os persistentes e de dentro: a geração também põe rebanhos e Olhos ali perto. */
    private static <T extends Mob> List<T> mobs(GameTestHelper helper, StructureStart start, Class<T> type, int count) {
        var plane = StructureSite.plane(helper);
        var found = StructureSite.entities(plane, start, type).stream().filter(mob -> mob.getClass() == type && mob.isPersistenceRequired() && start.getBoundingBox().inflatedBy(1).isInside(mob.blockPosition())).toList();
        helper.assertTrue(found.size() == count, found.size() + " " + type.getSimpleName() + " persistentes em " + start.getBoundingBox());
        for (T mob : found) helper.assertTrue(plane.noCollision(mob, mob.getBoundingBox().deflate(0.01)), type.getSimpleName() + " preso em " + mob.position());
        return found;
    }

    private static void finish(GameTestHelper helper, List<StructureStart> all) {
        for (var start : all) StructureSite.release(StructureSite.plane(helper), start);
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void camaEsquecida(GameTestHelper helper) {
        var all = build(helper, "forgotten_bed", 0, 4);
        reachable(helper, all, "forgotten_bed", Blocks.BARREL);
        finish(helper, all);
    }

    @GameTest(maxTicks = 400)
    public void ponteiroCaido(GameTestHelper helper) {
        var all = build(helper, "fallen_hand", 0, 4);
        reachable(helper, all, "fallen_hand", Blocks.BARREL);
        finish(helper, all);
    }

    @GameTest(maxTicks = 400)
    public void cercadoVazio(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = StructureSite.starts(plane, "empty_pen", plane.getChunkSource().randomState(), plane.getSeed(), 4, StructureSite.region("empty_pen"), 7);
        for (var start : all) for (var chunk : StructureSite.chunks(start)) {
            plane.getChunk(chunk.x(), chunk.z());
            plane.setChunkForced(chunk.x(), chunk.z(), true);
        }
        // Na geração de verdade o rebanho selvagem nasce depois do cercado; aqui ele já está lá e atrapalharia a conta.
        helper.runAfterDelay(20, () -> {
            for (var start : all) {
                StructureSite.entities(plane, start, Mob.class).forEach(Mob::discard);
                for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
            }
            reachable(helper, all, "empty_pen", Blocks.BARREL);
        });
        helper.runAfterDelay(25, () -> {
            for (var start : all) {
                mobs(helper, start, MistRam.class, 3);
                mobs(helper, start, SleeplessRam.class, 1);
            }
            finish(helper, all);
        });
    }

    @GameTest(maxTicks = 400)
    public void circuloDeEstatuas(GameTestHelper helper) {
        var all = build(helper, "statue_circle", 0, 4);
        reachable(helper, all, "statue_circle", Blocks.CHEST);
        helper.runAfterDelay(SETTLE, () -> {
            for (var start : all) {
                BlockPos chest = loot(helper, start, "statue_circle", Blocks.CHEST);
                var six = mobs(helper, start, ParalysisSentinel.class, 6);
                helper.assertTrue(six.stream().filter(s -> s.guise() == Guise.WAITING).count() == 1 && six.stream().filter(s -> s.guise() == Guise.STATUE).count() == 5, "disfarces: " + six.stream().map(ParalysisSentinel::guise).toList());
                for (var sentinel : six) {
                    double wanted = Math.toDegrees(Math.atan2(-(chest.getX() + 0.5 - sentinel.getX()), chest.getZ() + 0.5 - sentinel.getZ()));
                    for (float yaw : new float[] {sentinel.getYRot(), sentinel.getYHeadRot(), sentinel.yBodyRot})
                        helper.assertTrue(Math.abs(Mth.wrapDegrees(yaw - wanted)) <= 25, "de costas para o baú: " + yaw + ", e não " + wanted);
                }
            }
            finish(helper, all);
        });
    }

    @GameTest
    public void qualquerEstatuaPodeSerAVerdadeira(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var models = new HashSet<String>();
        for (var start : StructureSite.starts(plane, "statue_circle", plane.getChunkSource().randomState(), 3, 60, 5200, 7))
            models.add(((net.minecraft.world.level.levelgen.structure.TemplateStructurePiece) start.getPieces().getFirst()).createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(plane)).getStringOr("Template", ""));
        helper.assertTrue(models.size() == 6, "modelos: " + models);
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void bercario(GameTestHelper helper) {
        var all = build(helper, "cloud_nursery", 0, 4);
        reachable(helper, all, "cloud_nursery", Blocks.CHEST);
        helper.runAfterDelay(5, () -> {
            for (var start : all) mobs(helper, start, CloudAllay.class, 3);
            finish(helper, all);
        });
    }

    @GameTest(maxTicks = 400)
    public void quartoTrancado(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = build(helper, "locked_room", 0, 6);
        for (var start : all) {
            BlockPos chest = loot(helper, start, "locked_room", Blocks.CHEST);
            var box = start.getBoundingBox();
            helper.assertTrue(!StructureSite.reaches(fromOutside(plane, start), chest), "entra-se sem quebrar nada em " + box);
            BlockPos middle = new BlockPos(box.getCenter().getX(), box.minY() + 1, box.getCenter().getZ());
            helper.assertTrue(StructureSite.reaches(StructureSite.walk(plane, middle, box), chest), "de dentro não se chega ao baú em " + box);
        }
        helper.runAfterDelay(SETTLE, () -> {
            for (var start : all) {
                for (var eye : mobs(helper, start, BarkEye.class, 2))
                    helper.assertTrue(Direction.Plane.HORIZONTAL.stream().anyMatch(side -> plane.getBlockState(eye.blockPosition().relative(side)).is(BlockTags.LOGS)), "Olho solto em " + eye.position());
                var box = start.getBoundingBox();
                var crawler = mobs(helper, start, CrawlingPhantom.class, 1).getFirst();
                helper.assertTrue(box.inflatedBy(-2).isInside(crawler.blockPosition().above(2)), "Rastejante fora do quarto em " + crawler.position());
            }
            finish(helper, all);
        });
    }

    @GameTest(maxTicks = 400)
    public void oficina(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var all = build(helper, "watchmaker_workshop", 0, 4);
        reachable(helper, all, "watchmaker_workshop", Blocks.CHEST);
        helper.runAfterDelay(SETTLE, () -> {
            for (var start : all) for (var cuckoo : mobs(helper, start, Cuckoo.class, 3)) {
                BlockPos at = cuckoo.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 1, 2))) helper.assertTrue(plane.getBlockState(pos).getCollisionShape(plane, pos).isEmpty(), "sem espaço em volta do Cuco: " + plane.getBlockState(pos) + " em " + pos.subtract(at));
            }
            finish(helper, all);
        });
    }

    /** O relevo pode passar da altura do piso, e uma árvore pode estar no caminho: dentro não pode sobrar nada disso. */
    @GameTest(maxTicks = 400)
    public void interiorLivre(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        for (String id : List.of("forgotten_bed", "empty_pen", "statue_circle", "fallen_hand", "cloud_nursery", "locked_room", "watchmaker_workshop")) {
            var start = StructureSite.starts(plane, id, plane.getChunkSource().randomState(), plane.getSeed(), 11, StructureSite.region(id), 7).getLast();
            bury(plane, start);
            for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
            var left = StructureSite.find(plane, start, state -> state.is(Blocks.DIRT) || state.is(Blocks.OAK_LOG));
            helper.assertTrue(left.isEmpty(), left.size() + " blocos do relevo dentro de " + id + ", como " + (left.isEmpty() ? "" : left.getFirst()));
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis blocos de terra acima do piso, e um tronco no meio. */
    static void bury(ServerLevel plane, StructureStart start) {
        var box = start.getBoundingBox();
        for (var chunk : StructureSite.chunks(start)) plane.getChunk(chunk.x(), chunk.z());
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY() + 1, box.minZ(), box.maxX(), box.minY() + 6, box.maxZ())) plane.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2 | 16);
        for (int y = 1; y <= 8; y++) plane.setBlock(new BlockPos(box.getCenter().getX() + 1, box.minY() + y, box.getCenter().getZ() + 1), Blocks.OAK_LOG.defaultBlockState(), 2 | 16);
    }

    /** Por último: areia do tempo, névoa e teias vêm antes, e a estrutura limpa o seu espaço. */
    @GameTest
    public void ficamProntasDepoisDaNatureza(GameTestHelper helper) {
        for (String id : List.of("forgotten_bed", "empty_pen", "statue_circle", "fallen_hand", "cloud_nursery", "lavender_maze", "locked_room", "watchmaker_workshop"))
            helper.assertTrue(StructureSite.structure(StructureSite.plane(helper), id).value().step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.TOP_LAYER_MODIFICATION, id + " nasce cedo demais");
        helper.succeed();
    }

    @GameTest
    public void semHostisNasMedias(GameTestHelper helper) {
        for (String id : List.of("cloud_nursery", "lavender_maze", "locked_room", "watchmaker_workshop")) {
            var override = StructureSite.structure(StructureSite.plane(helper), id).value().spawnOverrides().get(MobCategory.MONSTER);
            helper.assertTrue(override != null && override.spawns().isEmpty() && override.boundingBox() == StructureSpawnOverride.BoundingBoxType.PIECE, "hostis nasceriam em " + id);
        }
        helper.succeed();
    }
}
