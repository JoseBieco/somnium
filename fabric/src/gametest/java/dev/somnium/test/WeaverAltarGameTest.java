package dev.somnium.test;

import java.util.List;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.boss.WeaverAltarBlockEntity.State;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.worldgen.structure.DialPiece;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WeaverAltarGameTest {
    static WeaverAltarBlockEntity altar(NightmareArena arena) {
        if (!arena.level().getBlockState(arena.floor().above()).is(SomniumBlocks.WEAVER_ALTAR)) arena.level().setBlock(arena.floor().above(), SomniumBlocks.WEAVER_ALTAR.defaultBlockState(), 3);
        return WeaverAltarBlockEntity.at(arena.level(), arena.floor());
    }

    /** Clique de verdade no altar, com {@code stack} na mão. */
    static void touch(NightmareArena arena, ServerPlayer player, ItemStack stack) {
        player.getInventory().setSelectedSlot(8); // os prêmios entram pelos primeiros
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = arena.floor().above();
        player.gameMode.useItemOn(player, arena.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static ItemStack hourglass() { return new ItemStack(SomniumItems.DREAM_HOURGLASS); }

    static List<NightmareWeaver> bosses(NightmareArena arena) { return arena.level().getEntitiesOfClass(NightmareWeaver.class, new AABB(arena.floor()).inflate(60)); }

    static boolean cocoon(NightmareArena arena) {
        var blocks = DialPiece.cocoon(arena.floor());
        long standing = blocks.stream().filter(pos -> arena.level().getBlockState(pos).is(SomniumBlocks.WEAVER_COCOON)).count();
        if (standing != 0 && standing != blocks.size()) throw new IllegalStateException("casulo pela metade: " + standing + " de " + blocks.size());
        return standing > 0;
    }

    private static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        for (BlockPos pos : DialPiece.cocoon(arena.floor())) arena.level().removeBlock(pos, false);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    @GameTest(maxTicks = 100)
    public void semAmpulheta(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 80);
        var player = arena.player(helper, 3, 0);
        var altar = altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            boolean before = cocoon(arena);
            StringBuilder spent = new StringBuilder();
            for (Item item : new Item[] {net.minecraft.world.item.Items.AIR, SomniumItems.SPECTRAL_HAND_BELL, SomniumItems.STELLAR_MEMBRANE}) {
                var stack = new ItemStack(item);
                touch(arena, player, stack);
                if (item != net.minecraft.world.item.Items.AIR && stack.getCount() != 1) spent.append(item);
            }
            boolean sleeping = altar.state() == State.SLEEPING && !altar.isCharged() && bosses(arena).isEmpty();
            close(arena, player);
            helper.assertTrue(before && sleeping && spent.isEmpty(), "casulo " + before + ", dormindo " + sleeping + ", gastou " + spent);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void despertaNoCriativo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 81);
        var player = arena.player(helper, 3, 0);
        player.setGameMode(GameType.CREATIVE);
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var stack = hourglass();
            touch(arena, player, stack);
            int left = stack.getCount(), count = bosses(arena).size();
            close(arena, player);
            helper.assertTrue(left == 1 && count == 1, "sobrou " + left + ", chefes " + count);
            helper.succeed();
        });
    }

    /** Também prova que um altar da 0.4.0, sem dado salvo, funciona. */
    @GameTest(maxTicks = 100)
    public void duasAmpulhetasNumAltarAntigo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 82);
        var first = arena.player(helper, 3, 0);
        var second = arena.player(helper, -3, 0);
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            arena.level().removeBlockEntity(arena.floor().above());
            ItemStack one = hourglass(), two = hourglass();
            touch(arena, first, one);
            touch(arena, second, two);
            var altar = altar(arena);
            var bosses = bosses(arena);
            String got = one.getCount() + " e " + two.getCount() + ", chefes " + bosses.size() + ", vida " + altar.maxHealth() + ", casulo " + cocoon(arena) + ", " + altar.state();
            close(arena, first, second);
            helper.assertTrue(got.equals("0 e 1, chefes 1, vida 525.0, casulo false, FIGHTING"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void escala(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 83);
        var players = new ServerPlayer[] {arena.player(helper, 3, 0), arena.player(helper, 19, 0), arena.player(helper, 0, 3), arena.player(helper, 0, 5)};
        players[3].setGameMode(GameType.SPECTATOR);
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            players[1].setPos(arena.at(47, 1, 0));
            touch(arena, players[0], hourglass());
            float max = altar(arena).maxHealth(), health = bosses(arena).getFirst().getHealth();
            close(arena, players);
            helper.assertTrue(max == 700 && health == 700, "vida " + health + " de " + max);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 800)
    public void abandonoERetomada(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 84);
        var player = arena.player(helper, 3, 0);
        altar(arena);
        float[] seen = new float[2];
        WeaverGameTest.ticks(helper, now -> {
            var altar = altar(arena);
            if (now == 5) touch(arena, player, hourglass());
            if (now == 6) bosses(arena).getFirst().setHealth(100);
            if (now == 7) player.setPos(arena.at(100, 1, 0));
            if (now == 205) helper.assertTrue(altar.state() == State.FIGHTING && bosses(arena).size() == 1, "desistiu cedo");
            if (now == 210) {
                helper.assertTrue(altar.state() == State.SLEEPING && bosses(arena).isEmpty() && cocoon(arena) && altar.isCharged(), "não dormiu: " + altar.state());
                seen[0] = altar.health();
                helper.assertTrue(JournalGameTest.boss(player, "nightmare_weaver").equals("lutou, perdeu, SEEN"), "Diário: " + JournalGameTest.boss(player, "nightmare_weaver"));
                player.setPos(arena.at(3, 1, 0));
            }
            if (now == 230) {
                helper.assertTrue(Math.abs(altar.health() - seen[0] - 17.5) < 0.1, "curou " + (altar.health() - seen[0]) + " em 20 ticks");
                touch(arena, player, ItemStack.EMPTY);
                seen[1] = altar.health();
                helper.assertTrue(altar.state() == State.FIGHTING && bosses(arena).getFirst().getHealth() == seen[1] && seen[1] < 125 && bosses(arena).getFirst().phase() == 2, "retomou com " + seen[1]);
                player.setPos(arena.at(100, 1, 0));
            }
            if (now < 740) return; // dorme em 430 e cura 0,875 por tick
            helper.assertTrue(altar.state() == State.SLEEPING && altar.health() == 350, "cura parou em " + altar.health());
            var friend = arena.player(helper, 5, 0);
            player.setPos(arena.at(3, 1, 0));
            touch(arena, player, ItemStack.EMPTY);
            float max = altar.maxHealth();
            close(arena, player, friend);
            helper.assertTrue(max == 525, "luta nova com " + max);
            helper.succeed();
        });
    }

    /** Fecha e reabre o altar como o disco faria. */
    static WeaverAltarBlockEntity reload(NightmareArena arena) {
        var level = arena.level();
        BlockPos pos = arena.floor().above();
        var saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        level.setBlockEntity(BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess()));
        return WeaverAltarBlockEntity.at(level, arena.floor());
    }

    /** Todos morreram e foram para casa: o chunk descarrega, mas o tempo do abandono conta. */
    @GameTest(maxTicks = 400)
    public void areaDescarregada(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 151);
        var player = arena.player(helper, 3, 0);
        altar(arena);
        BlockPos pos = arena.floor().above();
        var saved = new net.minecraft.nbt.CompoundTag[1];
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) touch(arena, player, hourglass());
            if (now == 6) bosses(arena).getFirst().setHealth(100);
            if (now == 10 || now == 65) {
                saved[0] = altar(arena).saveWithFullMetadata(arena.level().registryAccess());
                arena.level().removeBlockEntity(pos);
            }
            if (now == 60 || now == 295) arena.level().setBlockEntity(BlockEntity.loadStatic(pos, arena.level().getBlockState(pos), saved[0], arena.level().registryAccess()));
            if (now == 63) helper.assertTrue(altar(arena).state() == State.FIGHTING && bosses(arena).size() == 1, "50 ticks fora encerraram a luta");
            if (now < 298) return;
            var altar = altar(arena);
            String seen = altar.state() + ", vida " + altar.health() + ", chefes " + bosses(arena).size() + ", carregado " + altar.isCharged();
            boolean ok = altar.state() == State.SLEEPING && bosses(arena).isEmpty() && altar.isCharged() && altar.health() > 120 && altar.health() < 135;
            close(arena, player);
            helper.assertTrue(ok, "230 ticks fora: " + seen);
            helper.succeed();
        });
    }

    /** O servidor caiu e demorou a ter gente de volta: a espera não conta como abandono. */
    @GameTest(maxTicks = 100)
    public void servidorReligado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 155);
        var player = arena.player(helper, 3, 0);
        altar(arena);
        BlockPos pos = arena.floor().above();
        WeaverGameTest.ticks(helper, now -> {
            var level = arena.level();
            if (now == 5) touch(arena, player, hourglass());
            if (now == 6) bosses(arena).getFirst().setHealth(100);
            if (now == 10) {
                var saved = altar(arena).saveWithFullMetadata(level.registryAccess());
                saved.putLong("last_tick", Math.max(1, level.getGameTime() - level.getServer().getTickCount() + 1));
                saved.putLong("session", saved.getLongOr("session", 0) + 1);
                saved.putInt("away", 199); // qualquer tick contado a mais já encerraria a luta
                level.removeBlockEntity(pos);
                level.setBlockEntity(BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess()));
            }
            if (now != 14) return;
            var altar = altar(arena);
            String seen = altar.state() + ", vida " + altar.health() + ", chefes " + bosses(arena).size();
            close(arena, player);
            helper.assertTrue(seen.equals("FIGHTING, vida 100.0, chefes 1"), seen);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 1500)
    public void recarregaEDerrota(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 85);
        var player = arena.player(helper, 3, 0);
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) touch(arena, player, hourglass());
            if (now == 6) bosses(arena).getFirst().setHealth(200);
            if (now == 8) reload(arena);
            if (now == 12) {
                var altar = altar(arena);
                var bosses = bosses(arena);
                helper.assertTrue(bosses.size() == 1 && bosses.getFirst().getHealth() == 200 && bosses.getFirst().phase() == 2 && altar.isCharged() && altar.maxHealth() == 350 && altar.participants().contains(player.getUUID()), "voltou com " + bosses.size() + " chefes, vida " + altar.health());
                bosses.getFirst().kill(arena.level());
                helper.assertTrue(altar.state() == State.REFORMING && !altar.isCharged(), "morto, o altar ficou em " + altar.state());
                helper.assertTrue(JournalGameTest.boss(player, "nightmare_weaver").equals("lutou, STUDIED"), "Diário: " + JournalGameTest.boss(player, "nightmare_weaver"));
            }
            if (now == 600) reload(arena);
            if (now == 700) touch(arena, player, hourglass());
            if (now == 700) helper.assertTrue(player.getMainHandItem().getCount() == 1 && bosses(arena).isEmpty(), "despertou enquanto se refazia");
            if (now == 1205) helper.assertTrue(!cocoon(arena), "casulo cedo demais");
            if (now < 1216) return;
            var altar = altar(arena);
            boolean back = cocoon(arena) && altar.state() == State.SLEEPING;
            touch(arena, player, ItemStack.EMPTY);
            boolean asks = altar.state() == State.SLEEPING;
            close(arena, player);
            helper.assertTrue(back && asks, "casulo de volta " + back + ", pede outra Ampulheta " + asks);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void casuloOcupado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 86);
        var player = arena.player(helper, 3, 0);
        player.setNoGravity(true);
        player.setPos(arena.at(0, 9, 0));
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) helper.assertTrue(!cocoon(arena), "fechou em cima do jogador");
            if (now == 5) player.setPos(arena.at(8, 1, 0));
            if (now < 8) return;
            boolean closed = cocoon(arena);
            close(arena, player);
            helper.assertTrue(closed, "não voltou depois que ele saiu");
            helper.succeed();
        });
    }

    /** Num tick só: a dificuldade é do servidor inteiro, e os outros testes dependem dela. */
    @GameTest(maxTicks = 100)
    public void pacifico(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 87);
        var player = arena.player(helper, 3, 0);
        altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var server = arena.level().getServer();
            Difficulty before = arena.level().getDifficulty();
            var stack = hourglass();
            server.setDifficulty(Difficulty.PEACEFUL, true);
            touch(arena, player, stack);
            server.setDifficulty(before, true);
            boolean asleep = altar(arena).state() == State.SLEEPING && !altar(arena).isCharged();
            close(arena, player);
            helper.assertTrue(asleep && stack.getCount() == 1, "dormindo " + asleep + ", sobrou " + stack.getCount());
            helper.succeed();
        });
    }
}
