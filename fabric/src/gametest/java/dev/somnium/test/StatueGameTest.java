package dev.somnium.test;

import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.entity.ParalysisSentinel.Guise;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As Sentinelas do Círculo. Ficam em x = 0; os jogadores, em x positivo. */
public class StatueGameTest {
    private static final float LOOK = 90, AWAY = -90;

    private static ParalysisSentinel sentinel(NightmareArena arena, Guise guise) {
        var sentinel = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, 0);
        sentinel.setGuise(guise);
        return sentinel;
    }

    private static ServerPlayer player(NightmareArena arena, GameTestHelper helper, double x, double z, float yaw) {
        var player = arena.player(helper, x, z);
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        return player;
    }

    private static void close(NightmareArena arena, ServerPlayer... players) {
        for (var player : players) TestPlayers.leave(player);
        arena.close();
    }

    @GameTest(maxTicks = 100)
    public void estatuaNaoSofre(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 301);
        var player = player(arena, helper, 12, 0, AWAY);
        var statue = sentinel(arena, Guise.STATUE);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            Vec3 before = statue.position();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WakefulnessItems.SWORD));
            var sources = player.damageSources();
            for (var source : new net.minecraft.world.damagesource.DamageSource[] {sources.playerAttack(player), sources.lava(), sources.explosion(player, player), sources.magic(), sources.fall()})
                helper.assertTrue(!statue.hurtServer(arena.level(), source, 100), "sofreu " + source);
            arena.level().explode(null, statue.getX() - 2, statue.getY() + 1, statue.getZ(), 4, Level.ExplosionInteraction.NONE);
            statue.push(1, 1, 1);
            helper.assertTrue(!statue.canBeLeashed() && !statue.isPushable(), "coleira ou empurrão");
            helper.runAfterDelay(20, () -> {
                double moved = statue.position().distanceTo(before);
                int drops = arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(20)).size();
                boolean whole = statue.isAlive() && statue.getHealth() == statue.getMaxHealth();
                close(arena, player);
                helper.assertTrue(whole && moved < 0.05 && drops == 0, "inteira " + whole + ", andou " + moved + ", " + drops + " itens");
                helper.assertTrue(statue.getTarget() == null, "escolheu alvo com um jogador perto");
                helper.succeed();
            });
        });
    }

    /** Num tick só: a dificuldade é do servidor inteiro. */
    @GameTest
    public void pacifico(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 302);
        var statue = sentinel(arena, Guise.STATUE);
        var waiting = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 4, 1, 0);
        waiting.setGuise(Guise.WAITING);
        var common = arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 8, 1, 0);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, arena.level().registryAccess());
        statue.save(output);
        var server = arena.level().getServer();
        Difficulty before = arena.level().getDifficulty();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        for (var each : new ParalysisSentinel[] {statue, waiting, common}) each.checkDespawn();
        var loaded = EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, arena.level().registryAccess(), output.buildResult()), arena.level(), new EntitySpawnRequest(EntitySpawnReason.LOAD, false));
        server.setDifficulty(before, true);
        boolean stays = !statue.isRemoved(), leave = waiting.isRemoved() && common.isRemoved();
        arena.close();
        helper.assertTrue(stays && leave, "estátua fica " + stays + ", as outras somem " + leave);
        helper.assertTrue(loaded.isPresent() && loaded.get() instanceof ParalysisSentinel copy && copy.guise() == Guise.STATUE, "recarregada: " + loaded);
        helper.succeed();
    }

    private static ParalysisSentinel reload(NightmareArena arena, ParalysisSentinel sentinel) {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, arena.level().registryAccess());
        sentinel.save(output);
        return (ParalysisSentinel) EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, arena.level().registryAccess(), output.buildResult()), arena.level(), new EntitySpawnRequest(EntitySpawnReason.LOAD, false)).orElseThrow();
    }

    @GameTest
    public void recarrega(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 303);
        for (Guise guise : Guise.values()) {
            var found = reload(arena, sentinel(arena, guise)).guise();
            helper.assertTrue(found == guise, guise + " voltou " + found);
        }
        arena.close();
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void verdadeiraEspera(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 304);
        var player = player(arena, helper, 6.5, 0, AWAY);
        var waiting = sentinel(arena, Guise.WAITING);
        Vec3[] start = {null};
        helper.startSequence().thenIdle(20).thenExecute(() -> start[0] = waiting.position()).thenIdle(60).thenExecute(() -> {
            double moved = waiting.position().distanceTo(start[0]);
            boolean still = waiting.guise() == Guise.WAITING && waiting.isFrozen() && waiting.getTarget() == null;
            close(arena, player);
            helper.assertTrue(still && moved < 0.01, "quieta " + still + ", andou " + moved);
        }).thenSucceed();
    }

    @GameTest(maxTicks = 120)
    public void verdadeiraAcorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 305);
        var waiting = sentinel(arena, Guise.WAITING);
        var player = player(arena, helper, 4, 0, AWAY);
        helper.onEachTick(() -> {
            if (player.getHealth() == 20) return;
            var guise = waiting.guise();
            close(arena, player);
            helper.assertTrue(guise == Guise.NONE, "bateu disfarçada");
            helper.succeed();
        });
    }

    /** Quem não pode ser presa não protege quem pode. */
    @GameTest(maxTicks = 120)
    public void criativoNaoSegura(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 308);
        var waiting = sentinel(arena, Guise.WAITING);
        var creative = player(arena, helper, 2, 0, AWAY);
        creative.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var prey = player(arena, helper, 4, 0, AWAY);
        helper.startSequence().thenIdle(60).thenExecute(() -> {
            var guise = waiting.guise();
            close(arena, creative, prey);
            helper.assertTrue(guise == Guise.NONE, "o jogador no Criativo a segurou");
        }).thenSucceed();
    }

    /** No Pacífico ela não pode nem nascer: nasceria e sumiria a cada tick. */
    @GameTest
    public void naoNasceNoPacifico(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 309);
        var dark = arena.floor().offset(-15, 1, 0);
        var server = arena.level().getServer();
        Difficulty before = arena.level().getDifficulty();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        int born = 0;
        for (int i = 0; i < 200; i++) if (net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(SomniumEntities.PARALYSIS_SENTINEL, arena.level(), EntitySpawnReason.NATURAL, dark, arena.level().getRandom())) born++;
        server.setDifficulty(before, true);
        arena.close();
        helper.assertTrue(born == 0, born + " de 200 nasceriam no Pacífico");
        helper.succeed();
    }

    /** Um olhando segura a que está às costas do outro. */
    @GameTest(maxTicks = 120)
    public void vistaNaoAcorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 306);
        var watcher = player(arena, helper, 4, 2, LOOK);
        var other = player(arena, helper, 4, -1, AWAY);
        var waiting = sentinel(arena, Guise.WAITING);
        helper.startSequence().thenIdle(60).thenExecute(() -> {
            var guise = waiting.guise();
            close(arena, watcher, other);
            helper.assertTrue(guise == Guise.WAITING, "acordou vista");
        }).thenSucceed();
    }

    @GameTest(maxTicks = 60)
    public void golpeAcorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 307);
        var player = player(arena, helper, 8, 0, LOOK);
        var waiting = sentinel(arena, Guise.WAITING);
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            waiting.hurtServer(arena.level(), player.damageSources().playerAttack(player), 10);
            float health = waiting.getHealth();
            var guise = waiting.guise();
            close(arena, player);
            helper.assertTrue(guise == Guise.NONE && health < 40, guise + " com vida " + health);
        }).thenSucceed();
    }
}
