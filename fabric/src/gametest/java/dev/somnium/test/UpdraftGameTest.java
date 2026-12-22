package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Cada teste usa a própria plataforma no alto do Plano, longe das outras. A espera inicial é uma sequência porque
 * chamar runAfterDelay de dentro de outro runAfterDelay derruba o servidor de teste.
 */
public class UpdraftGameTest {
    private record Site(ServerLevel plane, BlockPos ground) {
        Vec3 at(double x, double up) { return Vec3.atBottomCenterOf(ground.above()).add(x, up, 0); }

        java.util.List<Updraft> drafts() { return plane.getEntitiesOfClass(Updraft.class, new AABB(ground).inflate(30)); }

        <T extends Mob> T spawn(EntityType<T> type, Vec3 at) {
            T mob = type.create(plane, EntitySpawnReason.COMMAND);
            mob.snapTo(at);
            mob.setNoAi(true);
            mob.setPersistenceRequired(); // outros testes põem jogadores longe daqui, e o jogo o removeria
            plane.addFreshEntity(mob);
            return mob;
        }

        void free() { chunks(false); }

        private Site chunks(boolean forced) {
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) plane.setChunkForced((ground.getX() >> 4) + x, (ground.getZ() >> 4) + z, forced);
            return this;
        }
    }

    private static Site site(GameTestHelper helper, int x) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        return new Site(plane, VegetationGameTest.platform(plane, x, 9, 2)).chunks(true);
    }

    @GameTest(maxTicks = 100)
    public void sinoADistancia(GameTestHelper helper) {
        Site near = site(helper, 1000), far = site(helper, 1100);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            for (Site site : new Site[] {near, far}) {
                BlockPos bell = site.ground.above();
                site.plane.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
                // O alcance conta do centro do Sino.
                site.spawn(SomniumEntities.CLOUD_ALLAY, Vec3.atCenterOf(bell).add(site == near ? 16 : 17, 0, 0));
                ((BellBlock) Blocks.BELL).attemptToRing(null, site.plane, bell, Direction.NORTH);
            }
            helper.assertTrue(near.drafts().size() == 1, "a 16 blocos: " + near.drafts().size());
            helper.assertTrue(far.drafts().isEmpty(), "a 17 blocos: " + far.drafts().size());
            near.free();
            far.free();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void blocoMusical(GameTestHelper helper) {
        Site site = site(helper, 1200);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            BlockPos note = site.ground.above();
            site.plane.setBlock(note, Blocks.NOTE_BLOCK.defaultBlockState(), 3);
            site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(3, 5));
            site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(30, 5));
            site.plane.setBlock(note.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
            helper.assertTrue(site.plane.getBlockState(note).getValue(NoteBlock.POWERED), "o bloco não tocou");
            var drafts = site.drafts();
            helper.assertTrue(drafts.size() == 1, "correntes: " + drafts.size());
            helper.assertTrue(drafts.getFirst().getY() == site.ground.getY() + 1, "a base não está no chão: " + drafts.getFirst().getY());
            site.free();
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 700)
    public void recargaDoAllay(GameTestHelper helper) {
        Site site = site(helper, 1300);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            CloudAllay allay = site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(0, 3));
            BellEffects.ring(site.plane, allay.position(), BellEffects.Source.HAND_BELL);
            BellEffects.ring(site.plane, allay.position(), BellEffects.Source.HAND_BELL);
            helper.assertTrue(site.drafts().size() == 1, "dois toques seguidos: " + site.drafts().size());
            helper.runAfterDelay(599, () -> {
                BellEffects.ring(site.plane, allay.position(), BellEffects.Source.HAND_BELL);
                helper.assertTrue(site.drafts().isEmpty(), "criou antes da recarga");
            });
            helper.runAfterDelay(600, () -> {
                BellEffects.ring(site.plane, allay.position(), BellEffects.Source.HAND_BELL);
                helper.assertTrue(site.drafts().size() == 1, "não criou depois da recarga");
                site.free();
                helper.succeed();
            });
        });
    }

    @GameTest(maxTicks = 250)
    public void coluna(GameTestHelper helper) {
        Site site = site(helper, 1400);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            CloudAllay allay = site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(0, 3));
            BellEffects.ring(site.plane, allay.position(), BellEffects.Source.BELL);
            Updraft draft = site.drafts().getFirst();
            AABB box = draft.getBoundingBox();
            helper.assertTrue(box.getXsize() == 3 && box.getYsize() == 24 && box.getZsize() == 3, "caixa " + box);
            helper.assertFalse(draft.shouldBeSaved(), "a corrente temporária seria salva");
            helper.assertTrue(Updraft.spawn(site.plane, site.at(20, 0), Updraft.PERMANENT).shouldBeSaved(), "a permanente não seria salva");
            helper.runAfterDelay(159, () -> helper.assertFalse(draft.isRemoved(), "acabou antes de 160"));
            helper.runAfterDelay(161, () -> {
                helper.assertTrue(draft.isRemoved(), "passou de 160");
                helper.assertTrue(site.drafts().size() == 1, "a permanente acabou");
                site.drafts().forEach(Updraft::discard);
                site.free();
                helper.succeed();
            });
        });
    }

    @GameTest(maxTicks = 500)
    public void semQueda(GameTestHelper helper) {
        Site site = site(helper, 1500);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            Updraft.spawn(site.plane, site.at(0, 0), 160);
            Mob pig = site.spawn(EntityTypes.PIG, site.at(0, 30));
            pig.setNoAi(false);
            pig.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); // não passeia para fora da coluna
            double[] lowest = {Double.MAX_VALUE};
            for (int i = 1; i <= 155; i++) helper.runAfterDelay(i, () -> lowest[0] = Math.min(lowest[0], pig.getY()));
            helper.runAfterDelay(400, () -> {
                helper.assertTrue(lowest[0] > site.ground.getY() + 1.5, "a corrente não segurou: " + lowest[0]);
                helper.assertTrue(pig.isAlive() && pig.onGround() && pig.getHealth() == pig.getMaxHealth(), "vida " + pig.getHealth() + ", y " + pig.getY());
                pig.discard();
                site.free();
                helper.succeed();
            });
        });
    }

    /** O Allay que chamou o vento paira no meio da coluna. Quem sobe passa por ele. */
    @GameTest(maxTicks = 200)
    public void allayNaoAtrapalhaASubida(GameTestHelper helper) {
        Site site = site(helper, 1800);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            CloudAllay allay = site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(0, 3));
            allay.hearBell(site.plane);
            Mob pig = site.spawn(EntityTypes.PIG, site.at(0.4, 0));
            pig.setNoAi(false);
            pig.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            double[] top = {0};
            for (int i = 1; i <= 120; i++) helper.runAfterDelay(i, () -> top[0] = Math.max(top[0], pig.getY() - site.ground.getY() - 1));
            helper.runAfterDelay(121, () -> {
                pig.discard();
                allay.discard();
                site.free();
                helper.assertTrue(top[0] > 22, "subiu só " + top[0]);
                helper.succeed();
            });
        });
    }

    /** Levado na guia, passa a ser de alguém: não some quando o jogador se afasta. */
    @GameTest
    public void allayLevadoNaGuiaNaoSome(GameTestHelper helper) {
        CloudAllay allay = SomniumEntities.CLOUD_ALLAY.create(helper.getLevel(), EntitySpawnReason.NATURAL);
        allay.snapTo(helper.absoluteVec(new Vec3(3.5, 3, 3.5)));
        allay.setNoAi(true);
        helper.getLevel().addFreshEntity(allay);
        helper.assertFalse(allay.isPersistenceRequired(), "já nasceu permanente, teste inválido");
        Mob holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(4, 2, 3));
        allay.setLeashedTo(holder, true);
        helper.runAfterDelay(5, () -> {
            allay.removeLeash();
            helper.assertTrue(allay.isPersistenceRequired(), "sumiria longe do jogador");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void acabaComAlguemDentro(GameTestHelper helper) {
        Site site = site(helper, 1600);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            Updraft.spawn(site.plane, site.at(0, 0), 5);
            Mob inside = site.spawn(EntityTypes.PIG, site.at(0, 20)), above = site.spawn(EntityTypes.PIG, site.at(0, 25)), outside = site.spawn(EntityTypes.PIG, site.at(3, 0));
            helper.runAfterDelay(6, () -> {
                for (Mob pig : new Mob[] {inside, above}) {
                    var effect = pig.getEffect(MobEffects.SLOW_FALLING);
                    helper.assertTrue(effect != null && effect.getDuration() >= 118 && effect.getDuration() <= 120, "queda lenta: " + effect);
                }
                helper.assertFalse(outside.hasEffect(MobEffects.SLOW_FALLING), "deu queda lenta a quem estava fora");
                inside.discard();
                above.discard();
                outside.discard();
                site.free();
                helper.succeed();
            });
        });
    }

    @GameTest(maxTicks = 100)
    public void semChao(GameTestHelper helper) {
        Site site = site(helper, 1700);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            CloudAllay allay = site.spawn(SomniumEntities.CLOUD_ALLAY, site.at(12, 5));
            BellEffects.ring(site.plane, allay.position(), BellEffects.Source.BELL);
            helper.assertTrue(site.drafts().size() == 1 && site.drafts().getFirst().getY() == allay.getY(), "base errada");
            site.free();
            helper.succeed();
        });
    }
}
