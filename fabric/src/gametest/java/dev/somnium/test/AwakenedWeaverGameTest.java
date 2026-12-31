package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import dev.somnium.boss.AwakenedRules;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAltarBlockEntity.State;
import dev.somnium.boss.awake.AllyDouble;
import dev.somnium.boss.awake.BorrowedPiece;
import dev.somnium.boss.awake.DarkDial;
import dev.somnium.boss.awake.SandTide;
import dev.somnium.boss.awake.TwoBells;
import dev.somnium.boss.watchmaker.Echo;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public class AwakenedWeaverGameTest {
    /** Vence os seis, menos {@code but}. */
    static void beat(ServerPlayer player, int but) {
        var data = SomniumSavedData.get(player.level().getServer());
        var id = player.getUUID();
        List<Runnable> marks = List.of(() -> data.markVictory(id), () -> data.markBogeymanVictory(id), () -> data.markWakerVictory(id), () -> data.markSandmanVictory(id), () -> data.markWatchmakerVictory(id), () -> data.markDoubleVictory(id));
        marks.stream().skip(but).forEach(Runnable::run);
    }

    private static ItemStack crouchTouch(NightmareArena arena, ServerPlayer player) {
        var stack = WeaverAltarGameTest.hourglass();
        player.setShiftKeyDown(true);
        WeaverAltarGameTest.touch(arena, player, stack);
        player.setShiftKeyDown(false);
        return stack;
    }

    static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(40)); }

    private static void strike(ServerPlayer player, Entity victim, float damage) {
        victim.setPortalCooldown(0);
        if (victim instanceof net.minecraft.world.entity.LivingEntity living) living.damageCooldownTime = 0;
        victim.hurtServer(player.level(), player.damageSources().playerAttack(player), damage);
    }

    /** Uma luta com ele já nesta vida, sem altar. */
    private static void fight(GameTestHelper helper, int slot, float health, java.util.function.Function<Scene, IntConsumer> script) {
        var arena = NightmareArena.open(helper, slot);
        var player = arena.player(helper, 12, 0);
        var boss = NightmareWeaver.wake(arena.level(), arena.floor(), health, 480, true);
        var scene = new Scene(helper, arena, player, boss);
        var steps = script.apply(scene);
        WeaverGameTest.ticks(helper, steps);
    }

    record Scene(GameTestHelper helper, NightmareArena arena, ServerPlayer player, NightmareWeaver boss) {
        void end(boolean ok, String what) {
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(ok, what);
            helper.succeed();
        }
    }

    @GameTest(maxTicks = 60)
    public void soQuemVenceuTodosOAcorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 940);
        var player = arena.player(helper, 3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            beat(player, 1);
            int kept = crouchTouch(arena, player).getCount();
            String got = kept + " " + altar.state();
            beat(player, 0);
            int left = crouchTouch(arena, player).getCount();
            var boss = altar.boss();
            got += ", " + left + " " + altar.state() + " " + altar.isAwake() + " " + altar.maxHealth() + " " + (boss != null && boss.isAwake());
            TestPlayers.leave(player);
            arena.level().removeBlock(arena.floor().above(), false);
            arena.close();
            helper.assertTrue(got.equals("1 SLEEPING, 0 FIGHTING true 430.0 true"), got);
            helper.succeed();
        });
    }

    /** Em pé, a luta é a de sempre, também para quem venceu todos; e um amigo que não venceu acorda o Desperto se quem venceu está ali. */
    @GameTest(maxTicks = 60)
    public void emPeELutaComumEGrupo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 941);
        var winner = arena.player(helper, 3, 0);
        var friend = arena.player(helper, -3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            beat(winner, 0);
            WeaverAltarGameTest.touch(arena, winner, WeaverAltarGameTest.hourglass());
            String got = altar.isAwake() + " " + altar.maxHealth();
            altar.boss().discard();
            arena.level().removeBlockEntity(arena.floor().above());
            var other = WeaverAltarGameTest.altar(arena);
            crouchTouch(arena, friend);
            got += ", " + other.isAwake() + " " + other.maxHealth();
            TestPlayers.leave(winner);
            TestPlayers.leave(friend);
            arena.level().removeBlock(arena.floor().above(), false);
            arena.close();
            helper.assertTrue(got.equals("false 525.0, true 645.0"), got);
            helper.succeed();
        });
    }

    /** Servidor religado no meio: volta desperto, com a vida que tinha. E um altar antigo, sem o campo, é o comum. */
    @GameTest(maxTicks = 60)
    public void oModoFicaSalvo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 942);
        var player = arena.player(helper, 3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                beat(player, 0);
                crouchTouch(arena, player);
                altar.boss().setHealth(300);
            }
            if (now != 8) return;
            var saved = altar.saveWithFullMetadata(arena.level().registryAccess());
            altar.boss().discard();
            var again = (dev.somnium.boss.WeaverAltarBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(altar.getBlockPos(), altar.getBlockState(), saved, arena.level().registryAccess());
            arena.level().setBlockEntity(again);
            again.tick(arena.level());
            String got = again.isAwake() + " " + again.boss().isAwake() + " " + again.boss().getHealth();
            saved.remove("awake");
            var old = (dev.somnium.boss.WeaverAltarBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(altar.getBlockPos(), altar.getBlockState(), saved, arena.level().registryAccess());
            got += ", " + old.isAwake();
            TestPlayers.leave(player);
            arena.level().removeBlock(arena.floor().above(), false);
            arena.close();
            helper.assertTrue(got.equals("true true 300.0, false"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void danoEnormeNaoPula(GameTestHelper helper) {
        fight(helper, 943, 480, scene -> now -> {
            scene.player.setHealth(20);
            if (now == 3) {
                scene.boss.open(20, scene.boss.position(), false);
                strike(scene.player, scene.boss, 100_000);
                helper.assertTrue(scene.boss.getHealth() == 408, "parou em " + scene.boss.getHealth());
            }
            if (now != 6) return;
            scene.end(scene.boss.borrowed() instanceof DarkDial, "pesadelo " + scene.boss.borrowed());
        });
    }

    @GameTest(maxTicks = 400)
    public void mostradorApagado(GameTestHelper helper) {
        List<String> got = new ArrayList<>();
        fight(helper, 944, 408, scene -> now -> {
            var boss = scene.boss;
            scene.player.setHealth(20);
            if (now == 5) {
                var dark = (DarkDial) boss.borrowed();
                int lit = Integer.numberOfTrailingZeros(dark.mask());
                got.add("horas " + Integer.bitCount(dark.mask()) + " só " + dark.only());
                for (int hour : new int[] {lit + 1, lit}) {
                    boss.setPos(DarkDial.spot(boss, hour).add(0, hour == lit ? 1.5 : 1.5, 0));
                    float before = boss.getHealth();
                    strike(scene.player, boss, 20);
                    got.add(boss.getHealth() < before ? "fere" : "não fere");
                }
            }
            if (now != 5 + AwakenedRules.BORROW_TICKS) return;
            scene.end(got.equals(List.of("horas 4 só DIVE", "não fere", "fere")) && boss.borrowed() == null, got + ", depois " + boss.borrowed());
        });
    }

    @GameTest(maxTicks = 300)
    public void sinosCalados(GameTestHelper helper) {
        fight(helper, 945, 312, scene -> now -> {
            var bells = all(scene.arena, BorrowedPiece.class);
            if (now < 50) scene.player.setHealth(20);
            if (now == 40) {
                helper.assertTrue(bells.size() == 2 && scene.boss.borrowed() instanceof TwoBells, "sinos " + bells.size());
                strike(scene.player, bells.getFirst(), 1);
                helper.assertTrue(!scene.boss.isOpen(), "um só já bastou");
                strike(scene.player, bells.getLast(), 1);
                scene.player.setPos(scene.arena.at(26, 1, 0));
            }
            if (now == 41) helper.assertTrue(scene.boss.isOpen() && bells.isEmpty(), "aberto " + scene.boss.isOpen() + ", sinos " + bells.size());
            if (now == 45) scene.player.setHealth(20);
            if (now != 180) return;
            boolean tolled = scene.player.getLastDamageSource() != null && scene.player.getLastDamageSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC);
            scene.end(!tolled, "tocou mesmo calado");
        });
    }

    @GameTest(maxTicks = 300)
    public void sinosTocam(GameTestHelper helper) {
        fight(helper, 946, 312, scene -> now -> {
            scene.player.setHealth(20);
            var last = scene.player.getLastDamageSource();
            boolean tolled = last != null && last.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC);
            if (now < 140) helper.assertTrue(!tolled, "tocou cedo, em " + now);
            if (tolled) scene.end(all(scene.arena, BorrowedPiece.class).isEmpty() && now <= 156, "em " + now);
            else if (now > 160) scene.end(false, "não tocou");
        });
    }

    @GameTest(maxTicks = 300)
    public void areia(GameTestHelper helper) {
        List<String> got = new ArrayList<>();
        fight(helper, 947, 216, scene -> {
            WeaverAltarGameTest.altar(scene.arena);
            int[] struck = {0};
            return now -> {
                var player = scene.player;
                // Um hostil ou um mergulho não entra na conta: só o que a maré faz.
                if (SandTide.grains(player) == 3 && struck[0] == 0) struck[0] = now;
                if (now < 118) { // nem empurrado para fora do caminho, nem protegido por outro golpe
                    player.setPos(scene.arena.at(12, 1, 0));
                    player.damageCooldownTime = 0;
                }
                player.setHealth(20);
                if (now == 4) got.add("grãos " + SandTide.grains(player));
                if (now == 118) {
                    got.add(struck[0] > 45 ? "maré feriu" : "maré em " + struck[0]);
                    got.add(SandTide.wash(scene.arena.level(), player) + " " + SandTide.grains(player) + " " + player.hasEffect(SomniumEffects.CLEAR_EYES));
                    player.setPos(scene.arena.at(0, 1.94, 0));
                }
                if (now > 118) player.setPos(scene.arena.at(0, 1.94, 0));
                if (now != 235) return;
                got.add("no altar " + SandTide.grains(player));
                scene.arena.level().removeBlock(scene.arena.floor().above(), false);
                scene.end(got.equals(List.of("grãos 2", "maré feriu", "true 0 true", "no altar 0")), got.toString());
            };
        });
    }

    @GameTest(maxTicks = 300)
    public void voltaTravada(GameTestHelper helper) {
        fight(helper, 948, 144, scene -> now -> {
            scene.player.setHealth(20);
            if (now != 30) return;
            var gears = all(scene.arena, BorrowedPiece.class);
            int count = gears.size();
            strike(scene.player, gears.get(0), 14);
            strike(scene.player, gears.get(1), 14);
            boolean open = scene.boss.isOpen();
            helper.runAfterDelay(110, () -> scene.end(count == 3 && open && all(scene.arena, Echo.class).isEmpty(), "engrenagens " + count + ", aberto " + open));
        });
    }

    /** Sem travar: ele volta à vida de antes, nunca acima do pesadelo; quem luta também, e o Eco fica. */
    @GameTest(maxTicks = 300)
    public void voltaFeita(GameTestHelper helper) {
        fight(helper, 949, 144, scene -> now -> {
            if (now < 100) scene.player.setHealth(20);
            if (now == 100) {
                scene.boss.setHealth(120);
                scene.player.setHealth(6);
            }
            if (now > 100 && now < 124 && all(scene.arena, Echo.class).isEmpty()) return;
            if (now < 100) return;
            if (now == 100) return;
            float his = scene.boss.getHealth(), mine = scene.player.getHealth();
            int echoes = all(scene.arena, Echo.class).size();
            scene.end(his == 144 && mine > 10 && echoes == 1, "ele " + his + ", jogador " + mine + ", ecos " + echoes);
        });
    }

    @GameTest(maxTicks = 300)
    public void oDuploDoMesmoLado(GameTestHelper helper) {
        fight(helper, 950, 57, scene -> now -> {
            scene.player.setHealth(20);
            var allies = all(scene.arena, AllyDouble.class);
            if (now == 90) helper.assertTrue(allies.size() == 1 && scene.boss.getHealth() < 57, "duplos " + allies.size() + ", vida " + scene.boss.getHealth());
            if (now == 91) scene.boss.kill(scene.arena.level());
            if (now != 95) return;
            scene.end(allies.isEmpty(), "ficou depois do fim");
        });
    }

    /** Sair no meio dos sinos: tudo some, e ao voltar os sinos descem de novo. */
    @GameTest(maxTicks = 600)
    public void sairNoMeio(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 951);
        var player = arena.player(helper, 12, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) {
                beat(player, 0);
                crouchTouch(arena, player);
                altar.boss().setHealth(279);
            }
            if (now == 6) altar.boss().begin(Attack.NEEDLES);
            if (now == 60) player.setPos(arena.at(100, 1, 0));
            if (now == 290) {
                helper.assertTrue(altar.state() == State.SLEEPING && all(arena, BorrowedPiece.class).isEmpty() && altar.isAwake(), altar.state() + " com " + all(arena, BorrowedPiece.class).size());
                player.setPos(arena.at(3, 1, 0));
                WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
                altar.boss().setHealth(279);
            }
            if (now != 340) return;
            var boss = altar.boss();
            boolean again = boss != null && boss.isAwake() && boss.borrowed() != null;
            TestPlayers.leave(player);
            for (var pos : dev.somnium.worldgen.structure.DialPiece.cocoon(arena.floor())) arena.level().removeBlock(pos, false);
            arena.level().removeBlock(arena.floor().above(), false);
            arena.close();
            helper.assertTrue(again, "não retomou");
            helper.succeed();
        });
    }

    private static void closeAltar(NightmareArena arena, ServerPlayer player) {
        TestPlayers.leave(player);
        for (var pos : dev.somnium.worldgen.structure.DialPiece.cocoon(arena.floor())) arena.level().removeBlock(pos, false);
        arena.level().removeBlock(arena.floor().above(), false);
        arena.close();
    }

    /** Perdeu para o Desperto, e ele descansou: tocar em pé traz de volta a luta comum. */
    @GameTest(maxTicks = 400)
    public void depoisDeleEmPeVoltaAComum(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 952);
        var player = arena.player(helper, 12, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) {
                beat(player, 0);
                crouchTouch(arena, player);
            }
            if (now >= 10 && now < 290) player.setPos(arena.at(100, 1, 0));
            if (now != 290) return;
            String got = altar.state() + " " + altar.isAwake();
            player.setPos(arena.at(3, 1, 0));
            WeaverAltarGameTest.touch(arena, player, ItemStack.EMPTY);
            got += ", " + altar.state() + " " + altar.isAwake() + " " + altar.maxHealth();
            closeAltar(arena, player);
            helper.assertTrue(got.equals("SLEEPING true, FIGHTING false 350.0"), got);
            helper.succeed();
        });
    }

    /** Religado no meio de um pesadelo, ele recomeça: fechar o mundo não é um jeito de pular. */
    @GameTest(maxTicks = 60)
    public void religarNaoPula(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 953);
        var player = arena.player(helper, 12, 0);
        var altar = new java.util.concurrent.atomic.AtomicReference<>(WeaverAltarGameTest.altar(arena));
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 5) {
                beat(player, 0);
                crouchTouch(arena, player);
                altar.get().boss().setHealth(360);
            }
            if (now == 10) {
                var saved = altar.get().saveWithFullMetadata(arena.level().registryAccess());
                altar.get().boss().discard();
                altar.set((dev.somnium.boss.WeaverAltarBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(altar.get().getBlockPos(), altar.get().getBlockState(), saved, arena.level().registryAccess()));
                arena.level().setBlockEntity(altar.get());
                altar.get().tick(arena.level());
            }
            if (now != 16) return;
            var borrowed = altar.get().boss().borrowed();
            closeAltar(arena, player);
            helper.assertTrue(borrowed instanceof DarkDial, "pesadelo " + borrowed);
            helper.succeed();
        });
    }

    /** Com todos fora da arena, o pesadelo espera; e volta de onde parou. */
    @GameTest(maxTicks = 500)
    public void deForaOPesadeloEspera(GameTestHelper helper) {
        fight(helper, 954, 312, scene -> now -> {
            var player = scene.player;
            player.setHealth(20);
            if (now >= 40 && now < 300) player.setPos(scene.arena.at(35, 1, 0));
            if (now == 299) helper.assertTrue(scene.boss.borrowed() instanceof TwoBells, "não esperou: " + scene.boss.borrowed());
            if (now == 300) player.setPos(scene.arena.at(12, 1, 0));
            var last = player.getLastDamageSource();
            if (now > 300 && last != null && last.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) scene.end(true, "");
            else if (now > 440) scene.end(false, "não tocou");
        });
    }

    /** Quem ouviu os sinos descerem não escapa do toque dando um passo para fora. */
    @GameTest(maxTicks = 300)
    public void sairNoUltimoInstanteNaoLivra(GameTestHelper helper) {
        fight(helper, 955, 312, scene -> {
            var friend = scene.arena.player(helper, 0, 12);
            return now -> {
                scene.player.setHealth(20);
                friend.setHealth(20);
                if (now >= 130) scene.player.setPos(scene.arena.at(35, 1, 0));
                if (now != 170) return;
                var last = scene.player.getLastDamageSource();
                TestPlayers.leave(friend);
                scene.end(last != null && last.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC), "escapou: " + last);
            };
        });
    }

    /** A areia sai dos olhos também de quem está fora quando tudo acaba. */
    @GameTest(maxTicks = 200)
    public void semAreiaDepoisDoFim(GameTestHelper helper) {
        fight(helper, 956, 216, scene -> now -> {
            scene.player.setHealth(20);
            if (now == 5) helper.assertTrue(SandTide.grains(scene.player) > 0, "sem areia");
            if (now >= 6) scene.player.setPos(scene.arena.at(35, 1, 0));
            if (now == 30) scene.boss.kill(scene.arena.level());
            if (now == 35) scene.end(SandTide.grains(scene.player) == 0, "grãos " + SandTide.grains(scene.player));
        });
    }

    /** No Criativo, para testar um mundo, não é preciso ter vencido ninguém. */
    @GameTest(maxTicks = 60)
    public void noCriativoQualquerUmOAcorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 957);
        var player = arena.player(helper, 3, 0);
        var altar = WeaverAltarGameTest.altar(arena);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            crouchTouch(arena, player);
            boolean awake = altar.isAwake() && altar.state() == State.FIGHTING;
            closeAltar(arena, player);
            helper.assertTrue(awake, "não acordou");
            helper.succeed();
        });
    }
}
