package dev.somnium.test;

import java.util.List;

import dev.somnium.block.RoseGlassBlock;
import dev.somnium.block.WatchHubBlock;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.boss.watchmaker.LateHour;
import dev.somnium.boss.watchmaker.MasterGear;
import dev.somnium.boss.watchmaker.WatchHubBlockEntity;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A luta com o Relojoeiro Cego numa rosácea de teste: o vitral, o relógio e as três engrenagens. A chegada fica ao sul. */
public class WatchmakerGameTest {
    static NightmareArena rose(GameTestHelper helper, int slot) {
        var arena = NightmareArena.open(helper, slot);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-13, 0, -13), arena.floor().offset(13, 0, 13))) {
            BlockPos way = pos.subtract(arena.floor());
            arena.level().setBlock(pos, SomniumBlocks.ROSE_GLASS.defaultBlockState().setValue(RoseGlassBlock.SIGN, RoseGlassBlock.Sign.at(way.getX(), way.getZ())), Block.UPDATE_CLIENTS);
        }
        arena.level().setBlockAndUpdate(arena.floor().above(), SomniumBlocks.WATCH_HUB.defaultBlockState().setValue(WatchHubBlock.FACING, Direction.SOUTH));
        return arena;
    }

    static WatchHubBlockEntity hub(NightmareArena arena) { return (WatchHubBlockEntity) arena.level().getBlockEntity(arena.floor().above()); }

    static Watchmaker boss(NightmareArena arena) { return hub(arena).boss(); }

    /** Chamar em todo tick: dá corda em 5 e 20. A luta começa em 20. */
    static void wake(NightmareArena arena, ServerPlayer player, int now) {
        if (now == 5 || now == 20) SandmanGameTest.use(arena, player, arena.floor().above());
    }

    static void hit(NightmareArena arena, ServerPlayer player, float damage) {
        boss(arena).damageCooldownTime = 0;
        boss(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), damage);
    }

    static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(30)); }

    static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    private static void strikeGear(NightmareArena arena, ServerPlayer player, int index, float damage) { hub(arena).gears().get(index).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), damage); }

    @GameTest(maxTicks = 100)
    public void perguntaAntes(GameTestHelper helper) {
        var arena = rose(helper, 780);
        var player = arena.player(helper, 0, 3);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 4) hit(arena, player, 7);
            wake(arena, player, now);
            if (now == 7) log.append(hub(arena).state()).append(' ').append(boss(arena).act()).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth());
            if (now != 22) return;
            log.append(' ').append(hub(arena).state()).append(' ').append(hub(arena).gears().size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("READY WORK true FIGHTING 3"), log.toString());
            helper.succeed();
        });
    }

    /** Sem travar: ele recupera a vida, o jogador a dele e o lugar, e o Eco repete cinco golpes nos mesmos ticks com metade do dano. */
    @GameTest(maxTicks = 400)
    public void aVoltaEOEco(GameTestHelper helper) {
        var arena = rose(helper, 781);
        var player = arena.player(helper, 0, 5);
        player.getInventory().add(new ItemStack(Items.APPLE, 5));
        var log = new StringBuilder();
        float[] full = {0}, plain = {0};
        int[] hits = {0}, late = {0};
        float[] last = {0};
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, player, now);
            if (now < 21) return;
            Watchmaker boss = boss(arena);
            if (now < 135) boss.stun(5);
            if (now == 25) {
                full[0] = boss.getHealth();
                hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_BACK - 1);
                player.setHealth(18);
            }
            if (now == 40) player.setPos(boss.position().add(2, 0, 0));
            if (now >= 50 && now <= 90 && now % 10 == 0) {
                float before = boss.getHealth();
                hit(arena, player, 10);
                plain[0] = before - boss.getHealth();
            }
            if (now == 95) {
                player.setHealth(5);
                player.getInventory().removeItem(player.getInventory().findSlotMatchingItem(new ItemStack(Items.APPLE)), 2);
                player.setPos(arena.at(-9, 1, -9));
            }
            if (now == 120) log.append(boss.getHealth() < full[0] - 5 * plain[0] + 1).append(' ');
            if (now == 126) {
                log.append(boss.getHealth() >= full[0] - 0.01).append(' ').append(player.getHealth()).append(' ').append(player.position().distanceTo(arena.at(0, 1, 5)) < 0.1).append(' ').append(player.getInventory().countItem(Items.APPLE)).append(' ').append(all(arena, Echo.class).size()).append(' ').append(all(arena, Echo.class).getFirst().distanceTo(player) > 1.2).append(' ');
                last[0] = boss.getHealth();
            }
            if (now > 126 && now < 235) {
                boss.stun(5);
                player.setHealth(20);
                float lost = last[0] - boss.getHealth();
                if (lost > 0.01) {
                    hits[0]++;
                    if (Math.abs(lost - plain[0] * 0.5F) > plain[0] * 0.12F || Math.abs((now - 126) - (hits[0] * 10 + 15)) > 2) late[0]++;
                    if (late[0] > 0) log.append("[golpe ").append(hits[0]).append(" em ").append(now).append(": ").append(lost).append(" de ").append(plain[0]).append(']');
                }
                last[0] = boss.getHealth();
            }
            if (now != 236) return;
            log.append(hits[0]).append(' ').append(late[0]).append(' ').append(all(arena, Echo.class).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true true 18.0 true 3 1 true 5 0 0"), log.toString());
            helper.succeed();
        });
    }

    /** Um bloco no destino deixa a pessoa onde está; quem acabou de entrar volta ao primeiro passo dele; e a Volta nunca tira vida. */
    @GameTest(maxTicks = 200)
    public void aVoltaNaoCastiga(GameTestHelper helper) {
        var arena = rose(helper, 782);
        var player = arena.player(helper, 0, 5);
        var late = arena.player(helper, 0, 18);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now < 21) {
                player.setHealth(10);
                late.setHealth(20);
            }
            wake(arena, player, now);
            if (now < 21) return;
            if (now < 130) boss(arena).stun(5);
            if (now == 25) hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_BACK - 1);
            if (now == 60) {
                player.setPos(arena.at(6, 1, 6));
                player.setHealth(19);
                arena.level().setBlockAndUpdate(arena.floor().offset(0, 1, 5), Blocks.STONE.defaultBlockState());
            }
            if (now == 90) late.setPos(arena.at(-7, 1, 7));
            if (now == 110) late.setPos(arena.at(-3, 1, 9));
            if (now != 128) return;
            log.append(player.position().distanceTo(arena.at(6, 1, 6)) < 0.1).append(' ').append(player.getHealth()).append(' ').append(late.position().distanceTo(arena.at(-7, 1, 7)) < 0.1);
            arena.level().removeBlock(arena.floor().offset(0, 1, 5), false);
            close(arena, player, late);
            helper.assertTrue(log.toString().equals("true 19.0 true"), log.toString());
            helper.succeed();
        });
    }

    /** Duas engrenagens no aviso travam e o atordoam; fora do aviso, nenhuma se quebra. */
    @GameTest(maxTicks = 200)
    public void travar(GameTestHelper helper) {
        var arena = rose(helper, 783);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        float[] health = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 23) {
                strikeGear(arena, player, 0, 99);
                log.append(hub(arena).gears().getFirst().state()).append(' ');
                hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_WARNING - 1);
            }
            if (now == 30) {
                hit(arena, player, 30);
                health[0] = boss(arena).getHealth();
                strikeGear(arena, player, 0, 99);
            }
            if (now == 121) {
                log.append(boss(arena).isStunned()).append(' ');
                strikeGear(arena, player, 2, 7);
                strikeGear(arena, player, 2, 7);
                log.append(boss(arena).isStunned()).append(' ');
            }
            if (now != 135) return;
            log.append(boss(arena).getHealth() == health[0]).append(' ').append(all(arena, Echo.class).size()).append(' ').append(hub(arena).turnTick() < 20);
            close(arena, player);
            helper.assertTrue(log.toString().equals("STILL false true true 0 true"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void umaEngrenagemNaoTrava(GameTestHelper helper) {
        var arena = rose(helper, 784);
        var player = arena.player(helper, 0, 5);
        float[] health = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 23) hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_WARNING - 1);
            if (now == 50) {
                hit(arena, player, 30);
                health[0] = boss(arena).getHealth();
                strikeGear(arena, player, 1, 99);
            }
            if (now != 146) return;
            boolean back = boss(arena).getHealth() > health[0];
            int echoes = all(arena, Echo.class).size();
            close(arena, player);
            helper.assertTrue(back && echoes == 1, "voltou " + back + ", ecos " + echoes);
            helper.succeed();
        });
    }

    /** Abaixo da metade, a Volta traz também um Eco dele, que repete o último ataque com metade do dano e some. */
    @GameTest(maxTicks = 300)
    public void oEcoDele(GameTestHelper helper) {
        var arena = rose(helper, 785);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, player, now);
            if (now < 134) player.setHealth(20);
            if (now == 21) boss(arena).setHealth(150);
            if (now > 21 && now < 130) boss(arena).stun(5);
            // Cem ticks abaixo da metade: a Volta não o tira de lá.
            if (now == 132) boss(arena).begin(Attack.PINCER);
            if (now == 134) {
                boss(arena).stun(10);
                hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - 5);
            }
            if (now == 142) log.append(all(arena, LateHour.class).size()).append(' ');
            if (now > 140) boss(arena).stun(5);
            if (now > 140) boss(arena).hear(player.position());
            if (now == 190) log.append(player.getHealth()).append(' ');
            if (now != 220) return;
            log.append(all(arena, LateHour.class).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("1 16.5 0"), log.toString());
            helper.succeed();
        });
    }

    /** Cego: agachado não se ouve; correndo, sim. Um golpe também o entrega. */
    @GameTest(maxTicks = 120)
    public void ouve(GameTestHelper helper) {
        var arena = rose(helper, 786);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now < 21) return;
            Watchmaker boss = boss(arena);
            boss.stun(5);
            boolean moving = now >= 25 && now < 35 || now >= 45 && now < 55;
            player.setShiftKeyDown(now < 40);
            player.setSprinting(now >= 45);
            Vec3 step = moving ? new Vec3(0.25, 0, 0) : Vec3.ZERO;
            player.setPos(player.position().add(step));
            player.setKnownMovement(step);
            if (now == 36) log.append(boss.heard().distanceTo(boss.center()) < 0.1).append(' ');
            if (now == 55) log.append(boss.heard().distanceTo(player.position()) < 0.6).append(' ');
            if (now == 58) {
                player.setSprinting(false);
                player.setPos(arena.at(-6, 1, 2));
                hit(arena, player, 5);
                log.append(boss.heard().distanceTo(player.position()) < 0.1);
            }
            if (now != 60) return;
            close(arena, player);
            helper.assertTrue(log.toString().equals("true true true"), log.toString());
            helper.succeed();
        });
    }

    /** Vencido, não morre: pergunta as horas, some na luz e descansa. O servidor que volta não o duplica. */
    @GameTest(maxTicks = 260)
    public void derrota(GameTestHelper helper) {
        var arena = rose(helper, 787);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).begin(Attack.GLASS);
            if (now == 40) {
                log.append(arena.level().getBlockState(arena.floor().offset(3, 0, 3)).getValue(RoseGlassBlock.LIT)).append(' ');
                hit(arena, player, 9000);
            }
            if (now == 42) log.append(hub(arena).state()).append(' ').append(boss(arena).act()).append(' ').append(arena.level().getBlockState(arena.floor().offset(3, 0, 3)).getValue(RoseGlassBlock.LIT)).append(' ');
            if (now == 170) {
                log.append(boss(arena).isInvisible()).append(' ');
                BlockPos pos = arena.floor().above();
                var saved = hub(arena).saveWithFullMetadata(arena.level().registryAccess());
                saved.putLong("rest_until", 0);
                arena.level().removeBlockEntity(pos);
                arena.level().setBlockEntity(BlockEntity.loadStatic(pos, arena.level().getBlockState(pos), saved, arena.level().registryAccess()));
            }
            if (now != 180) return;
            log.append(hub(arena).state()).append(' ').append(all(arena, Watchmaker.class).size()).append(' ').append(all(arena, MasterGear.class).size()).append(' ').append(boss(arena).isInvisible());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true RESTING REST false true READY 1 3 false"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void rosaceaVazia(GameTestHelper helper) {
        var arena = rose(helper, 788);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).setHealth(100);
            if (now == 30) player.setPos(arena.at(0, 1, 18));
            if (now == 215) log.append(hub(arena).state());
            if (now != 245) return;
            log.append(' ').append(hub(arena).state()).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth()).append(' ').append(boss(arena).act());
            close(arena, player);
            helper.assertTrue(log.toString().equals("FIGHTING READY true WORK"), log.toString());
            helper.succeed();
        });
    }

    /** De um pilar a que os golpes dele não chegam, ninguém o fere; um bloco abaixo, os dois se alcançam. */
    @GameTest(maxTicks = 80)
    public void pilar(GameTestHelper helper) {
        var arena = rose(helper, 789);
        var player = arena.player(helper, 0, 3);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now != 25) return;
            for (int high : new int[] {5, 4}) {
                float before = boss(arena).getHealth();
                player.setPos(arena.at(0, 1 + high, 3));
                hit(arena, player, 10);
                log.append(boss(arena).getHealth() < before).append(' ');
            }
            close(arena, player);
            helper.assertTrue(log.toString().equals("false true "), log.toString());
            helper.succeed();
        });
    }

    /** A Volta não larga ninguém sobre uma mola, ao lado de um reloginho, nem no ar sem amparo. */
    @GameTest(maxTicks = 200)
    public void aVoltaNaoArmaCilada(GameTestHelper helper) {
        var arena = rose(helper, 790);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now < 21) return;
            if (now < 130) boss(arena).stun(5);
            if (now == 22) player.setPos(arena.at(5, 7, 5));
            if (now == 25) hub(arena).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_BACK - 1);
            if (now == 40) player.setPos(arena.at(-6, 1, 6));
            if (now == 110) {
                dev.somnium.boss.watchmaker.FloorSpring.set(arena.level(), boss(arena), arena.at(5, 1, 5));
                dev.somnium.boss.watchmaker.DrawerWatch.drop(arena.level(), boss(arena), arena.at(4, 1, 5));
            }
            if (now != 126) return;
            log.append(player.getY() > arena.floor().getY() + 5).append(' ').append(player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)).append(' ').append(all(arena, dev.somnium.boss.watchmaker.FloorSpring.class).size() + all(arena, dev.somnium.boss.watchmaker.DrawerWatch.class).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true true 0"), log.toString());
            helper.succeed();
        });
    }

    /** O golpe do Eco e o do reloginho não mexem na trégua de quem luta. */
    @GameTest(maxTicks = 80)
    public void aTreguaEDeQuemLuta(GameTestHelper helper) {
        var arena = rose(helper, 791);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now != 25) return;
            Watchmaker boss = boss(arena);
            boss.damageCooldownTime = 0;
            boss.burst(arena.level(), player);
            float before = boss.getHealth();
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 8);
            boolean open = boss.getHealth() < before;
            close(arena, player);
            helper.assertTrue(open, "o estouro engoliu o golpe do jogador");
            helper.succeed();
        });
    }

    /** Passado o descanso, ele volta à bancada; e recarregado em pleno descanso, não se despede de novo. */
    @GameTest(maxTicks = 260)
    public void voltaDoDescanso(GameTestHelper helper) {
        var arena = rose(helper, 792);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) {
                boss(arena).setPos(arena.at(6, 1, 6));
                hit(arena, player, 9000);
            }
            if (now == 40 || now == 60) {
                BlockPos pos = arena.floor().above();
                var saved = hub(arena).saveWithFullMetadata(arena.level().registryAccess());
                arena.level().removeBlockEntity(pos);
                arena.level().setBlockEntity(BlockEntity.loadStatic(pos, arena.level().getBlockState(pos), saved, arena.level().registryAccess()));
            }
            if (now == 50) log.append(boss(arena).isInvisible()).append(' ');
            if (now == 70) {
                boss(arena).setPos(arena.at(6, 1, 6));
                var saved = hub(arena).saveWithFullMetadata(arena.level().registryAccess());
                saved.putLong("rest_until", 0);
                hub(arena).loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), saved));
            }
            if (now != 75) return;
            log.append(hub(arena).state()).append(' ').append(boss(arena).position().distanceTo(hub(arena).bench()) < 0.1).append(' ').append(boss(arena).isInvisible());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true READY true false"), log.toString());
            helper.succeed();
        });
    }
}
