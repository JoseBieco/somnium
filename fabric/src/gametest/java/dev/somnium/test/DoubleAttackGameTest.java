package dev.somnium.test;

import dev.somnium.boss.mirror.DoubleRules;
import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.TheDouble;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Cada ataque do Duplo, com a resposta certa e com quem não responde. */
public class DoubleAttackGameTest {
    private static final int DUEL = 90;

    /** {@code now} conta desde o começo do aviso. */
    private interface Script { boolean tick(NightmareArena arena, ServerPlayer player, int now); }

    /** @param duel com ele já do lado do jogador, ou ainda atrás da moldura */
    private static void play(GameTestHelper helper, int slot, Attack attack, boolean duel, Vec3 spot, Script script) {
        var arena = DoubleGameTest.room(helper, slot);
        var player = arena.player(helper, 0, 6);
        int start = duel ? DUEL : 25;
        WeaverGameTest.ticks(helper, now -> {
            if (now <= start) player.setHealth(20);
            DoubleGameTest.wake(arena, player, now);
            if (duel && (now == 24 || now == 27)) DoubleGameTest.trip(arena, player);
            if (duel && now >= 30 && now < start) boss(arena).stun(5);
            if (now == (duel ? 30 : 24)) player.setPos(arena.at(spot.x, spot.y, spot.z));
            if (duel && now == start) {
                boss(arena).stun(0);
                boss(arena).setPos(arena.at(0, 1, 10));
            }
            if (now < start) return;
            if (now == start + (duel ? 5 : 0)) boss(arena).begin(attack);
            if (now < start + 5 && duel || script.tick(arena, player, now - start - (duel ? 5 : 0))) return;
            DoubleGameTest.close(arena, player);
            helper.succeed();
        });
    }

    private static TheDouble boss(NightmareArena arena) { return DoubleGameTest.boss(arena); }

    private static void check(GameTestHelper helper, ServerPlayer player, float health) { helper.assertTrue(player.getHealth() == health, "vida " + player.getHealth() + ", esperada " + health); }

    @GameTest(maxTicks = 100)
    public void maoRente(GameTestHelper helper) {
        play(helper, 870, Attack.HAND, false, new Vec3(3, 1, 1.5), (arena, player, now) -> {
            if (now < 24) return true;
            check(helper, player, 15);
            return false;
        });
    }

    @GameTest(maxTicks = 100)
    public void maoDeLonge(GameTestHelper helper) {
        play(helper, 871, Attack.HAND, false, new Vec3(3, 1, 1.5), (arena, player, now) -> {
            if (now == 8) player.setPos(arena.at(3, 1, 3.5));
            if (now < 24) return true;
            check(helper, player, 20);
            return false;
        });
    }

    /** Quem encosta na moldura e fica, chama a Mão. */
    @GameTest(maxTicks = 160)
    public void ficarRenteChamaAMao(GameTestHelper helper) {
        var arena = DoubleGameTest.room(helper, 872);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            DoubleGameTest.wake(arena, player, now);
            if (now == 22) player.setPos(arena.at(2, 1, 1.4));
            if (now < 23) return;
            boolean hand = boss(arena).attack() == Attack.HAND;
            if (!hand && now < 22 + 3 * DoubleRules.LOITER) return;
            DoubleGameTest.close(arena, player);
            helper.assertTrue(hand, "não veio a Mão");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 120)
    public void estilhacosParado(GameTestHelper helper) {
        play(helper, 873, Attack.SHARDS, false, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now < 50) return true;
            check(helper, player, 16);
            return false;
        });
    }

    /** Um passo para o lado, depois que a mira fecha, e o leque passa em volta. */
    @GameTest(maxTicks = 120)
    public void estilhacosEntreOsCacos(GameTestHelper helper) {
        play(helper, 874, Attack.SHARDS, false, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now == 16) player.setPos(arena.at(1.4, 1, 5));
            if (now < 50) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void investidaParado(GameTestHelper helper) {
        play(helper, 875, Attack.CHARGE, true, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now < 40) return true;
            check(helper, player, 13);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void investidaDeLado(GameTestHelper helper) {
        play(helper, 876, Attack.CHARGE, true, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now == 12) player.setPos(arena.at(2.2, 1, 5));
            if (now < 40) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void guardaDeFrente(GameTestHelper helper) {
        float[] before = {0};
        play(helper, 877, Attack.GUARD, true, new Vec3(0, 1, 8), (arena, player, now) -> {
            if (now == 0) before[0] = boss(arena).getHealth();
            if (now == 22) DoubleGameTest.hit(arena, player, 10);
            if (now < 24) return true;
            helper.assertTrue(boss(arena).getHealth() == before[0], "o golpe de frente entrou");
            check(helper, player, 15);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void guardaPorTras(GameTestHelper helper) {
        float[] before = {0};
        play(helper, 878, Attack.GUARD, true, new Vec3(0, 1, 8), (arena, player, now) -> {
            if (now == 0) before[0] = boss(arena).getHealth();
            if (now == 20) player.setPos(boss(arena).position().add(0, 0, 2));
            if (now == 21) DoubleGameTest.hit(arena, player, 10);
            if (now < 24) return true;
            helper.assertTrue(boss(arena).getHealth() < before[0], "o golpe por trás não entrou");
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void flechaParado(GameTestHelper helper) {
        play(helper, 879, Attack.SHOT, true, new Vec3(0, 1, 4), (arena, player, now) -> {
            if (now < 60) return true;
            helper.assertTrue(player.getHealth() <= 15, "vida " + player.getHealth());
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void flechaAndandoDeLado(GameTestHelper helper) {
        play(helper, 880, Attack.SHOT, true, new Vec3(-5, 1, 4), (arena, player, now) -> {
            player.setPos(player.position().add(0.2, 0, 0));
            if (now < 50) return true;
            check(helper, player, 20);
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void sombraDeCostas(GameTestHelper helper) {
        play(helper, 881, Attack.SHADOW, true, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now == 0) player.setYRot(0);
            if (now < 34) return true;
            check(helper, player, 12);
            return false;
        });
    }

    /** Virar-se para onde ele sai apara o golpe e o deixa tonto. */
    @GameTest(maxTicks = 200)
    public void sombraEncarada(GameTestHelper helper) {
        play(helper, 882, Attack.SHADOW, true, new Vec3(0, 1, 5), (arena, player, now) -> {
            if (now == 0) player.setYRot(0);
            if (now == 26) player.setYRot(180);
            if (now < 34) return true;
            helper.assertTrue(boss(arena).isStunned(), "não ficou tonto");
            check(helper, player, 20);
            return false;
        });
    }

    /** Se o único jogador some no instante em que o ataque começa, ele fica onde está. */
    @GameTest(maxTicks = 200)
    public void semNinguemParaMirar(GameTestHelper helper) {
        var arena = DoubleGameTest.room(helper, 883);
        var player = arena.player(helper, 0, 6);
        var spots = new java.util.ArrayList<Double>();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            DoubleGameTest.wake(arena, player, now);
            if (now == 24 || now == 27) DoubleGameTest.trip(arena, player);
            if (now == 30) player.setPos(arena.at(0, 1, 6));
            if (now < 80 || now > 166) return;
            var boss = DoubleGameTest.boss(arena);
            if (now == 80 || now == 130) {
                boss.begin(now == 80 ? Attack.CHARGE : Attack.SHADOW);
                player.setPos(arena.at(0, 1, 40));
            }
            if (now == 115 || now == 165) spots.add(boss.position().distanceTo(arena.at(0, 1, 0)));
            if (now != 166) return;
            DoubleGameTest.close(arena, player);
            helper.assertTrue(spots.stream().allMatch(far -> far < 20), "foi parar longe: " + spots);
            helper.succeed();
        });
    }

    /** De costas para a parede não há lugar atrás: ele sai ao lado, e não de cara para quem ia apará-lo sem fazer nada. */
    @GameTest(maxTicks = 200)
    public void sombraNaParede(GameTestHelper helper) {
        play(helper, 884, Attack.SHADOW, true, new Vec3(0, 1, 13.2), (arena, player, now) -> {
            player.setYRot(180); // olha para a moldura, de costas para a parede
            if (now < 40) return true;
            check(helper, player, 12);
            return false;
        });
    }
}
