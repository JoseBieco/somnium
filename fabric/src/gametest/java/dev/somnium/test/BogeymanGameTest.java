package dev.somnium.test;

import java.util.List;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity.State;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BogeymanGameTest {
    /** O quarto virado para o sul, com a caixa de música pronta. */
    static NightmareArena room(GameTestHelper helper, int slot) {
        var arena = NightmareArena.open(helper, slot);
        GiantRoomGameTest.place(arena, Rotation.NONE);
        return arena;
    }

    static BlockPos boxPos(NightmareArena arena) { return arena.floor().offset(RoomLayout.MUSIC_BOX); }

    static MusicBoxBlockEntity box(NightmareArena arena) { return (MusicBoxBlockEntity) arena.level().getBlockEntity(boxPos(arena)); }

    /** Clique de verdade na caixa. */
    static void wind(NightmareArena arena, ServerPlayer player) {
        BlockPos pos = boxPos(arena);
        player.gameMode.useItemOn(player, arena.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static List<Bogeyman> bosses(NightmareArena arena) { return arena.level().getEntitiesOfClass(Bogeyman.class, new AABB(arena.floor()).inflate(40)); }

    static long lit(NightmareArena arena) {
        return RoomLayout.LAMPS.stream().filter(lamp -> arena.level().getBlockState(arena.floor().offset(lamp)).getValue(GiantLampBlock.LIT)).count();
    }

    static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().removeBlock(boxPos(arena), false);
        arena.close();
    }

    /** Fecha e reabre a caixa como o disco faria. */
    static void reload(NightmareArena arena, java.util.function.Consumer<CompoundTag> edit) {
        var level = arena.level();
        BlockPos pos = boxPos(arena);
        var saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        edit.accept(saved);
        level.removeBlockEntity(pos);
        level.setBlockEntity(BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess()));
    }

    @GameTest(maxTicks = 100)
    public void darCorda(GameTestHelper helper) {
        var arena = room(helper, 330);
        var first = arena.player(helper, 5, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            long before = lit(arena);
            wind(arena, first);
            wind(arena, first);
            var bosses = bosses(arena);
            String got = before + " e " + lit(arena) + " abajures, " + bosses.size() + " chefe, vida " + bosses.getFirst().getHealth() + ", " + box(arena).state() + ", " + box(arena).litLamps();
            close(arena, first);
            helper.assertTrue(got.equals("6 e 2 abajures, 1 chefe, vida 440.0, FIGHTING, 2"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void vidaPorJogador(GameTestHelper helper) {
        var arena = room(helper, 331);
        var players = new ServerPlayer[] {arena.player(helper, 5, 5), arena.player(helper, -5, 5), arena.player(helper, 0, 16)};
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            wind(arena, players[0]);
            float health = bosses(arena).getFirst().getHealth();
            close(arena, players);
            helper.assertTrue(health == 660, "dois dentro e um fora: " + health);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void luzesDoJogador(GameTestHelper helper) {
        var arena = room(helper, 332);
        var level = arena.level();
        var player = arena.player(helper, 5, 5);
        for (int i = 0; i < 16; i++) level.setBlockAndUpdate(arena.floor().offset(-10 + i % 4, 1, 4 + i / 4), Blocks.TORCH.defaultBlockState());
        for (int i = 0; i < 4; i++) level.setBlockAndUpdate(arena.floor().offset(11, 1, 5 + i), Blocks.LANTERN.defaultBlockState());
        BlockPos lava = arena.floor().offset(-11, 1, -11), outside = arena.floor().offset(8, 1, 16);
        level.setBlockAndUpdate(lava, Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(outside, Blocks.TORCH.defaultBlockState());
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                player.setPos(arena.at(0, 1, 3)); // longe, para não recolher nada
                wind(arena, player);
            }
            if (now != 7) return;
            int torches = 0, lanterns = 0;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(20))) {
                if (item.getItem().is(Items.TORCH)) torches += item.getItem().getCount();
                if (item.getItem().is(Items.LANTERN)) lanterns += item.getItem().getCount();
            }
            boolean cold = level.getBlockState(lava).isAir(), kept = level.getBlockState(outside).is(Blocks.TORCH);
            level.removeBlock(outside, false);
            close(arena, player);
            helper.assertTrue(torches == 16 && lanterns == 4 && cold && kept, torches + " tochas, " + lanterns + " lanternas, lava sumiu " + cold + ", de fora ficou " + kept);
            helper.succeed();
        });
    }

    /** As luzes que se desfazem ao quebrar voltam inteiras. */
    @GameTest(maxTicks = 100)
    public void luzesInteiras(GameTestHelper helper) {
        var arena = room(helper, 363);
        var level = arena.level();
        var player = arena.player(helper, 5, 5);
        var lights = List.of(Items.SEA_LANTERN, Items.GLOWSTONE, Items.ENDER_CHEST, Items.CAMPFIRE);
        for (int i = 0; i < lights.size(); i++) level.setBlockAndUpdate(arena.floor().offset(-10 + 2 * i, 1, 6), net.minecraft.world.level.block.Block.byItem(lights.get(i)).defaultBlockState());
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                player.setPos(arena.at(0, 1, 3));
                wind(arena, player);
            }
            if (now != 7) return;
            var dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(20)).stream().map(item -> item.getItem().toString()).sorted().toList();
            close(arena, player);
            helper.assertTrue(dropped.equals(lights.stream().map(light -> new ItemStack(light).toString()).sorted().toList()), "caíram " + dropped);
            helper.succeed();
        });
    }

    /** Num tick só: a dificuldade é do servidor inteiro. */
    @GameTest(maxTicks = 100)
    public void pacifico(GameTestHelper helper) {
        var arena = room(helper, 333);
        var player = arena.player(helper, 5, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            var server = arena.level().getServer();
            Difficulty before = arena.level().getDifficulty();
            server.setDifficulty(Difficulty.PEACEFUL, true);
            wind(arena, player);
            server.setDifficulty(before, true);
            String got = box(arena).state() + ", " + bosses(arena).size() + ", " + lit(arena);
            close(arena, player);
            helper.assertTrue(got.equals("READY, 0, 6"), got);
            helper.succeed();
        });
    }

    /** O dano que um golpe de 10 tira, sem armadura. */
    private static void damage(GameTestHelper helper, int slot, int light, boolean hidden, float expected) {
        var arena = room(helper, slot);
        var player = arena.player(helper, 3, 5);
        BlockPos feet = arena.floor().offset(5, 1, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 5) return;
            var level = arena.level();
            if (now == 5) {
                wind(arena, player);
                for (var lamp : RoomLayout.LAMPS) GiantLampBlock.set(level, arena.floor().offset(lamp), false);
                level.setBlockAndUpdate(feet, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light));
            }
            var boss = bosses(arena).getFirst();
            boss.setNoAi(true);
            boss.hide(hidden);
            boss.setPos(Vec3.atBottomCenterOf(feet));
            boss.getAttribute(Attributes.ARMOR).setBaseValue(0);
            if (now < 15 || level.getBrightness(LightLayer.BLOCK, feet) != light) return;
            float before = boss.getHealth();
            boss.hurtServer(level, level.damageSources().playerAttack(player), 10);
            float lost = before - boss.getHealth();
            close(arena, player);
            helper.assertTrue(Math.abs(lost - expected) < 0.01, "perdeu " + lost + " na luz " + light);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void danoNaLuz(GameTestHelper helper) { damage(helper, 334, 8, false, 10); }

    @GameTest(maxTicks = 400)
    public void danoNoEscuro(GameTestHelper helper) { damage(helper, 335, 7, false, 2); }

    @GameTest(maxTicks = 400)
    public void danoEscondido(GameTestHelper helper) { damage(helper, 336, 15, true, 0); }

    @GameTest(maxTicks = 100)
    public void deForaNaoFere(GameTestHelper helper) {
        var arena = room(helper, 337);
        var inside = arena.player(helper, 3, 5);
        var outside = arena.player(helper, 8, 16);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) wind(arena, inside);
            if (now != 7) return;
            var boss = bosses(arena).getFirst();
            boss.setNoAi(true);
            boss.hide(false);
            boss.stun(10);
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(outside), 10);
            float health = boss.getHealth();
            close(arena, inside, outside);
            helper.assertTrue(health == 440, "vida " + health);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void todosSairam(GameTestHelper helper) {
        var arena = room(helper, 338);
        var player = arena.player(helper, 5, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) wind(arena, player);
            if (now == 6) bosses(arena).getFirst().setHealth(50);
            if (now == 7) player.setPos(arena.at(8, 1, 17));
            if (now == 200) helper.assertTrue(box(arena).state() == State.FIGHTING && bosses(arena).size() == 1, "desistiu cedo");
            if (now != 212) return;
            String got = box(arena).state() + ", " + bosses(arena).size() + ", " + lit(arena) + ", " + JournalGameTest.boss(player, "bogeyman");
            player.setPos(arena.at(5, 1, 5));
            wind(arena, player);
            float health = bosses(arena).getFirst().getHealth();
            close(arena, player);
            helper.assertTrue(got.equals("READY, 0, 6, lutou, perdeu, SEEN") && health == 440, got + ", nova luta com " + health);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void vencido(GameTestHelper helper) {
        var arena = room(helper, 339);
        var player = arena.player(helper, 5, 5);
        WeaverGameTest.ticks(helper, now -> {
            long time = arena.level().getGameTime();
            if (now == 5) wind(arena, player);
            if (now == 8) bosses(arena).getFirst().kill(arena.level());
            if (now == 100) {
                helper.assertTrue(box(arena).state() == State.RESTING && bosses(arena).isEmpty() && lit(arena) == 6, "vencido: " + box(arena).state() + ", " + bosses(arena).size() + ", " + lit(arena));
                wind(arena, player);
                helper.assertTrue(bosses(arena).isEmpty(), "aceitou corda logo depois");
                reload(arena, saved -> {
                    long left = saved.getLongOr("rest_until", 0) - time;
                    helper.assertTrue(left > 23_850 && left <= 24_000, "descansa por mais " + left);
                    saved.putLong("rest_until", time + 20); // o resto passou com o chunk descarregado
                });
            }
            if (now == 110) {
                wind(arena, player);
                helper.assertTrue(box(arena).state() == State.RESTING, "aceitou antes da hora");
            }
            if (now != 125) return;
            wind(arena, player);
            int count = bosses(arena).size();
            String pages = JournalGameTest.boss(player, "bogeyman");
            close(arena, player);
            helper.assertTrue(count == 1, "não aceitou depois do descanso");
            helper.assertTrue(pages.equals("lutou, STUDIED"), "Diário: " + pages);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void servidorReiniciado(GameTestHelper helper) {
        var arena = room(helper, 340);
        var player = arena.player(helper, 5, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) wind(arena, player);
            if (now == 10) {
                helper.assertFalse(bosses(arena).getFirst().getType().canSerialize(), "o chefe iria para o disco");
                reload(arena, saved -> {});
            }
            if (now != 14) return;
            String got = box(arena).state() + ", " + bosses(arena).size() + ", " + lit(arena);
            close(arena, player);
            helper.assertTrue(got.equals("READY, 0, 6"), got);
            helper.succeed();
        });
    }
}
