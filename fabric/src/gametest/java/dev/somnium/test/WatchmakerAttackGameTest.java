package dev.somnium.test;

import java.util.List;

import dev.somnium.boss.watchmaker.DrawerWatch;
import dev.somnium.boss.watchmaker.FloorSpring;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Cada ataque do Relojoeiro, com a resposta certa e com quem não responde. Ele ouviu o jogador uma vez, no começo. */
public class WatchmakerAttackGameTest {
    /** {@code now} conta desde o começo do aviso. */
    private interface Script { boolean tick(NightmareArena arena, ServerPlayer player, int now); }

    private static void play(GameTestHelper helper, int slot, Attack attack, Script script) {
        var arena = WatchmakerGameTest.rose(helper, slot);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 25) player.setHealth(20);
            WatchmakerGameTest.wake(arena, player, now);
            if (now == 25) {
                boss(arena).hear(player.position());
                boss(arena).begin(attack);
            }
            if (now < 25 || script.tick(arena, player, now - 25)) return;
            WatchmakerGameTest.close(arena, player);
            helper.succeed();
        });
    }

    private static Watchmaker boss(NightmareArena arena) { return WatchmakerGameTest.boss(arena); }

    private static void check(GameTestHelper helper, ServerPlayer player, float health) { helper.assertTrue(player.getHealth() == health, "vida " + player.getHealth() + ", esperada " + health); }

    /** Um passo de corrida, com o barulho que ele faz. */
    private static void run(ServerPlayer player, Vec3 step) {
        player.setSprinting(true);
        player.setPos(player.position().add(step));
        player.setKnownMovement(step);
    }

    @GameTest(maxTicks = 120)
    public void pincaParado(GameTestHelper helper) {
        play(helper, 800, Attack.PINCER, (arena, player, now) -> {
            if (now < 28) return true;
            check(helper, player, 13);
            return false;
        });
    }

    /** Agachado, a dois passos dali, a pinça cai no lugar antigo. */
    @GameTest(maxTicks = 120)
    public void pincaCalado(GameTestHelper helper) {
        play(helper, 801, Attack.PINCER, (arena, player, now) -> {
            player.setShiftKeyDown(true);
            Vec3 step = now < 22 ? new Vec3(0.1, 0, 0) : Vec3.ZERO;
            player.setPos(player.position().add(step));
            player.setKnownMovement(step);
            if (now < 28) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void marteladasParado(GameTestHelper helper) {
        play(helper, 802, Attack.HAMMER, (arena, player, now) -> {
            if (now < 62) return true;
            check(helper, player, 2);
            return false;
        });
    }

    /** Quem corre em linha reta é previsto. */
    @GameTest(maxTicks = 160)
    public void marteladasEmLinhaReta(GameTestHelper helper) {
        play(helper, 803, Attack.HAMMER, (arena, player, now) -> {
            if (now == 0) player.setPos(arena.at(-9, 1, 6));
            run(player, new Vec3(0.25, 0, 0));
            if (now < 62) return true;
            helper.assertTrue(player.getHealth() <= 14, "vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void marteladasEmCurva(GameTestHelper helper) {
        play(helper, 804, Attack.HAMMER, (arena, player, now) -> {
            // Vira a cada golpe, meio segundo antes dele.
            double angle = Math.toRadians(now < 6 ? 0 : now < 26 ? 110 : now < 46 ? 220 : 330);
            run(player, new Vec3(Math.cos(angle) * 0.27, 0, Math.sin(angle) * 0.27));
            if (now < 62) return true;
            check(helper, player, 20);
            return false;
        });
    }

    /** Quem pisa leva uma vez, sobe acima do pêndulo, e a mola some. */
    @GameTest(maxTicks = 300)
    public void molas(GameTestHelper helper) {
        var log = new StringBuilder();
        play(helper, 805, Attack.SPRINGS, (arena, player, now) -> {
            if (now == 32) {
                var springs = WatchmakerGameTest.all(arena, FloorSpring.class);
                log.append(springs.size() >= 6).append(' ').append(player.getHealth()).append(' ');
                boss(arena).stun(200);
                player.setPos(springs.getFirst().position());
            }
            if (now == 34) log.append(player.getHealth()).append(' ').append(player.getDeltaMovement().y > 0.9).append(' ');
            if (now == 34) player.setPos(arena.at(12.5, 1, 12.5));
            if (now < 200) return true;
            log.append(WatchmakerGameTest.all(arena, FloorSpring.class).size());
            helper.assertTrue(log.toString().equals("true 20.0 16.0 true 0"), log.toString());
            return false;
        });
    }

    @GameTest(maxTicks = 260)
    public void penduloParado(GameTestHelper helper) {
        play(helper, 806, Attack.PENDULUM, (arena, player, now) -> {
            if (now == 0) player.setPos(boss(arena).center().add(0, 0, 3));
            if (now == 1) boss(arena).hear(player.position());
            if (now == 62) check(helper, player, 12);
            return now < 62;
        });
    }

    @GameTest(maxTicks = 260)
    public void penduloForaDaLinha(GameTestHelper helper) {
        play(helper, 807, Attack.PENDULUM, (arena, player, now) -> {
            if (now == 0) player.setPos(boss(arena).center().add(0, 0, 3));
            if (now == 1) boss(arena).hear(player.position());
            // Sai pelo lado da linha, a passo, depois que ela trava.
            if (now >= 26 && now < 40) player.setPos(player.position().add(boss(arena).pendulum().getForward().multiply(1, 0, 1).normalize().scale(0.2)));
            if (now < 135) return true;
            check(helper, player, 20);
            return false;
        });
    }

    private static Vec3 spot(NightmareArena arena, WatchmakerRules.Sign sign, boolean same) {
        for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(i * 30 + 15), x = Math.cos(angle) * 7, z = Math.sin(angle) * 7;
            if (WatchmakerRules.sign(x, z) == sign == same) return boss(arena).center().add(x, 0, z);
        }
        throw new IllegalStateException();
    }

    private static WatchmakerRules.Sign shown(NightmareArena arena) { return WatchmakerRules.Sign.values()[boss(arena).lens().ordinal() - Watchmaker.Lens.SUN.ordinal()]; }

    @GameTest(maxTicks = 160)
    public void vitralNoSinalDaLupa(GameTestHelper helper) {
        play(helper, 808, Attack.GLASS, (arena, player, now) -> {
            if (now == 10) player.setPos(spot(arena, shown(arena), true));
            if (now < 54) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void vitralNoSinalErrado(GameTestHelper helper) {
        play(helper, 809, Attack.GLASS, (arena, player, now) -> {
            if (now == 10) player.setPos(spot(arena, shown(arena), false));
            if (now < 54) return true;
            check(helper, player, 13);
            return false;
        });
    }

    /** Com 150 ms de atraso, o servidor vê a parada 6 ticks depois do som: cem vezes, nenhum dano. */
    @GameTest(maxTicks = 160)
    public void instanteComAtraso(GameTestHelper helper) {
        play(helper, 810, Attack.INSTANT, (arena, player, now) -> {
            if (now < 45 + 6) run(player, new Vec3(now % 20 < 10 ? 0.28 : -0.28, 0, 0));
            else if (now < 45 + 9) player.setPos(player.position().add(0.1, 0, 0)); // o passo que sobra
            if (now < 75) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 160)
    public void instanteAndando(GameTestHelper helper) {
        play(helper, 811, Attack.INSTANT, (arena, player, now) -> {
            run(player, new Vec3(now % 40 < 20 ? 0.13 : -0.13, 0, 0));
            if (now < 75) return true;
            check(helper, player, 14);
            return false;
        });
    }

    /** Chutado contra ele, o reloginho estoura ali e o fere. */
    @GameTest(maxTicks = 200)
    public void gavetasChutadas(GameTestHelper helper) {
        var log = new StringBuilder();
        float[] full = {0};
        play(helper, 812, Attack.DRAWERS, (arena, player, now) -> {
            Watchmaker boss = boss(arena);
            if (now == 60) {
                List<DrawerWatch> watches = WatchmakerGameTest.all(arena, DrawerWatch.class);
                log.append(watches.size()).append(' ');
                watches.stream().skip(1).forEach(DrawerWatch::discard);
                boss.stun(60);
                full[0] = boss.getHealth();
                var watch = watches.getFirst();
                watch.setPos(boss.position().add(0, 0, 4));
                player.setPos(boss.position().add(0, 0, 6));
                SandmanGameTest.look(player, boss.position());
                player.setXRot(0);
                watch.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            }
            if (now < 72) return true;
            log.append(boss.getHealth() < full[0]).append(' ').append(player.getHealth());
            helper.assertTrue(log.toString().equals("5 true 20.0"), log.toString());
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void gavetasEstouramEmQuemFica(GameTestHelper helper) {
        play(helper, 813, Attack.DRAWERS, (arena, player, now) -> {
            if (now == 60) {
                var watches = WatchmakerGameTest.all(arena, DrawerWatch.class);
                watches.stream().skip(1).forEach(DrawerWatch::discard);
                boss(arena).stun(80);
                player.setPos(watches.getFirst().position().add(1, 0, 0));
            }
            if (now < 125) return true;
            check(helper, player, 15);
            return false;
        });
    }

    /** O canto da mureta não é abrigo: o som de lá é ouvido lá. */
    @GameTest(maxTicks = 160)
    public void oCantoNaoAbriga(GameTestHelper helper) {
        play(helper, 814, Attack.PINCER, (arena, player, now) -> {
            if (now == 0) {
                player.setPos(boss(arena).center().add(13.1, 0, 13.1));
                boss(arena).hear(player.position());
            }
            if (now == 29) {
                check(helper, player, 13);
                player.setHealth(20);
                player.damageCooldownTime = 0;
                boss(arena).begin(Attack.HAMMER);
                boss(arena).hear(player.position());
            }
            if (now < 48) return true;
            check(helper, player, 14);
            return false;
        });
    }

    /** O sinal que vale é o do bloco sob os pés, também nos blocos que a divisa corta. */
    @GameTest(maxTicks = 160)
    public void vitralValeOBloco(GameTestHelper helper) {
        play(helper, 815, Attack.GLASS, (arena, player, now) -> {
            if (now == 10) {
                var safe = shown(arena);
                Vec3 middle = boss(arena).center(), best = null;
                for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) for (double a : new double[] {-0.45, 0.45}) for (double b : new double[] {-0.45, 0.45})
                    if (WatchmakerRules.sign(x, z) == safe && WatchmakerRules.sign(x + a, z + b) != safe && Math.hypot(x, z) > 4) best = middle.add(x + a, 0, z + b);
                player.setPos(best);
            }
            if (now < 54) return true;
            check(helper, player, 20);
            return false;
        });
    }
}
