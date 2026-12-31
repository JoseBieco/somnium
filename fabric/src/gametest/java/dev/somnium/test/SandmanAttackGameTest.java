package dev.somnium.test;

import java.util.List;

import dev.somnium.boss.sandman.SandSheep;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.boss.sandman.Whirlpool;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cada ataque do João Pestana, com a resposta certa e com quem fica parado. */
public class SandmanAttackGameTest {
    /** {@code now} conta desde que o aviso aparece para todos. */
    private interface Script { boolean tick(NightmareArena arena, ServerPlayer player, int now); }

    private static void play(GameTestHelper helper, int slot, Attack attack, Script script) {
        var arena = SandmanGameTest.patio(helper, slot);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 35) player.setHealth(20);
            SandmanGameTest.wake(arena, player, now);
            if (now == 25) SandmanGameTest.boss(arena).begin(attack);
            if (now < 35 || script.tick(arena, player, now - 35)) return;
            SandmanGameTest.close(arena, player);
            helper.succeed();
        });
    }

    private static Sandman boss(NightmareArena arena) { return SandmanGameTest.boss(arena); }

    private static int grains(NightmareArena arena, ServerPlayer player) { return SandmanGameTest.hub(arena).eyes(player).grains(); }

    private static <T extends Entity> List<T> all(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(30)); }

    private static void check(GameTestHelper helper, NightmareArena arena, ServerPlayer player, float health, int grains) {
        helper.assertTrue(player.getHealth() == health && grains(arena, player) == grains, "vida " + player.getHealth() + ", grãos " + grains(arena, player));
    }

    @GameTest(maxTicks = 120)
    public void punhadoDeFrente(GameTestHelper helper) {
        play(helper, 720, Attack.HANDFUL, (arena, player, now) -> {
            SandmanGameTest.look(player, boss(arena).position());
            if (now < 26) return true;
            check(helper, arena, player, 17, 1);
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void punhadoDeCostas(GameTestHelper helper) {
        play(helper, 721, Attack.HANDFUL, (arena, player, now) -> {
            SandmanGameTest.look(player, player.position().scale(2).subtract(boss(arena).position()));
            if (now < 26) return true;
            check(helper, arena, player, 20, 0);
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void punhadoNoEscudo(GameTestHelper helper) {
        play(helper, 722, Attack.HANDFUL, (arena, player, now) -> {
            SandmanGameTest.look(player, boss(arena).position());
            if (now == 0) {
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                player.startUsingItem(InteractionHand.OFF_HAND);
            }
            player.doTick();
            if (now < 26) return true;
            check(helper, arena, player, 20, 0);
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void estocadaParado(GameTestHelper helper) {
        play(helper, 723, Attack.LUNGE, (arena, player, now) -> {
            if (now < 26) return true;
            check(helper, arena, player, 13, 0);
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void estocadaDesviada(GameTestHelper helper) {
        play(helper, 724, Attack.LUNGE, (arena, player, now) -> {
            if (now >= 10 && now < 20) player.setPos(player.position().add(0.2, 0, 0)); // meio segundo de reação
            if (now < 26) return true;
            check(helper, arena, player, 20, 0);
            return false;
        });
    }

    /** De frente, nem espada nem flecha entram, e a flecha volta. Pelas costas, o pano rasga. */
    @GameTest(maxTicks = 160)
    public void girando(GameTestHelper helper) {
        var log = new StringBuilder();
        Arrow[] arrow = {null};
        float[] full = {0};
        play(helper, 725, Attack.SPIN, (arena, player, now) -> {
            Sandman boss = boss(arena);
            Vec3 ahead = Vec3.directionFromRotation(0, boss.getYRot());
            if (now < 30) player.setPos(boss.position().add(ahead.scale(5)));
            if (now == 30) {
                full[0] = boss.getHealth();
                SandmanGameTest.hit(arena, player, 10);
                log.append(boss.getHealth() == full[0]).append(' ');
                Vec3 from = boss.position().add(ahead.scale(4)).add(0, 1.5, 0);
                arrow[0] = new Arrow(arena.level(), player, new ItemStack(Items.ARROW), null);
                arrow[0].setPos(from);
                arrow[0].shoot(-ahead.x, 0, -ahead.z, 2, 0);
                arena.level().addFreshEntity(arrow[0]);
                player.setPos(player.position().add(0, 6, 0)); // fora do caminho da volta
            }
            if (now == 34) log.append(boss.getHealth() == full[0]).append(' ').append(arrow[0].getDeltaMovement().dot(ahead) > 0.5).append(' ');
            if (now == 40) {
                player.setPos(boss.position().subtract(ahead.scale(2)));
                SandmanGameTest.hit(arena, player, 10);
                log.append(boss.getHealth() < full[0]).append(' ').append(boss.isStunned());
            }
            if (now == 40 + SandmanRules.TORN_TICKS - 3) log.append(' ').append(boss.isStunned());
            if (now < 40 + SandmanRules.TORN_TICKS + 3) return true;
            helper.assertTrue(log.append(' ').append(boss.isStunned()).toString().equals("true true true true true true false"), log.toString());
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void girandoAlcancaQuemFicaNaFrente(GameTestHelper helper) {
        play(helper, 726, Attack.SPIN, (arena, player, now) -> {
            if (now < 60) return true;
            helper.assertTrue(player.getHealth() < 20 && grains(arena, player) == 0, "vida " + player.getHealth());
            return false;
        });
    }

    /** Quem fica apanha uma vez por torre, mas sobe com ela; e a torre se desfaz sozinha. */
    @GameTest(maxTicks = 400)
    public void castelinhosSobem(GameTestHelper helper) {
        var log = new StringBuilder();
        play(helper, 727, Attack.CASTLES, (arena, player, now) -> {
            if (now == 31) {
                log.append(player.getHealth()).append(' ').append(player.getY() - arena.at(0, 1, 0).y).append(' ').append(arena.level().getBlockState(player.blockPosition().below()).is(SomniumBlocks.SAND_SPIRE)).append(' ');
                player.setPos(arena.at(12, 1, 12));
            }
            if (now > 31) player.setPos(player.position().add(now % 60 < 30 ? 0.25 : -0.25, 0, 0));
            if (now > 100) boss(arena).stun(5);
            if (now < 320) return true;
            boolean left = BlockPos.betweenClosedStream(arena.floor().offset(-16, 1, -16), arena.floor().offset(16, 4, 16)).anyMatch(pos -> arena.level().getBlockState(pos).is(SomniumBlocks.SAND_SPIRE));
            helper.assertTrue(log.append(left).toString().equals("15.0 2.0 true false"), log.toString());
            return false;
        });
    }

    @GameTest(maxTicks = 200)
    public void castelinhosAndando(GameTestHelper helper) {
        play(helper, 728, Attack.CASTLES, (arena, player, now) -> {
            if (now >= 10) player.setPos(player.position().add(0.13, 0, 0)); // nem corre
            if (now < 95) return true;
            check(helper, arena, player, 20, 0);
            return false;
        });
    }

    @GameTest(maxTicks = 260)
    public void mareNoPiso(GameTestHelper helper) {
        play(helper, 729, Attack.TIDE, (arena, player, now) -> {
            if (now < 125) return true;
            check(helper, arena, player, 15, 1);
            return false;
        });
    }

    /** A onda que se vê anda com a que fere, e some com o ataque. */
    @GameTest(maxTicks = 200)
    public void mareTemOnda(GameTestHelper helper) {
        var arena = SandmanGameTest.patio(helper, 742);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            SandmanGameTest.wake(arena, player, now);
            if (now == 22) SandmanGameTest.boss(arena).begin(Attack.TIDE);
            if (now != 70 && now != 113 && now != 120) return;
            var waves = arena.level().getEntitiesOfClass(dev.somnium.boss.sandman.SandWave.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(30));
            log.append(waves.size()).append(' ');
            if (now == 113) log.append(waves.getFirst().position().distanceTo(SandmanGameTest.boss(arena).center()) < 2).append(' ');
            if (now == 113) SandmanGameTest.boss(arena).stun(20);
            if (now != 120) return;
            SandmanGameTest.close(arena, player);
            helper.assertTrue(log.toString().equals("0 1 true 0 "), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 260)
    public void mareNaBordaDaFonte(GameTestHelper helper) {
        play(helper, 730, Attack.TIDE, (arena, player, now) -> {
            player.setPos(arena.at(-8, 2, -6.8));
            if (now < 125) return true;
            check(helper, arena, player, 20, 0);
            return false;
        });
    }

    /** O puxão arrasta quem está parado até o buraco; quem anda para fora escapa. As contas são as do cliente, na relva do jogo. */
    @GameTest(maxTicks = 200)
    public void redemoinho(GameTestHelper helper) {
        play(helper, 731, Attack.WHIRL, (arena, player, now) -> {
            if (now == 0) player.setPos(player.position().add(3, 0, 0));
            if (now == 31) {
                var hole = all(arena, Whirlpool.class).getFirst();
                helper.assertTrue(survives(hole, 0) < 0 && survives(hole, 0.098) > 0, "parado " + survives(hole, 0) + ", andando " + survives(hole, 0.098));
                player.setPos(hole.position());
            }
            if (now < 40) return true;
            check(helper, arena, player, 14, 1);
            return false;
        });
    }

    /** A que distância da boca acaba quem começa a 3 blocos e anda para fora com esta força por tick. */
    private static double survives(Whirlpool hole, double walk) {
        Vec3 at = hole.position().add(3, 0, 0), speed = Vec3.ZERO;
        for (int i = 0; i < 60; i++) {
            speed = speed.add(hole.pull(at)).add(walk, 0, 0);
            at = at.add(speed);
            speed = speed.scale(0.546);
            if (at.x - hole.getX() <= Whirlpool.MOUTH) return -1;
        }
        return at.x - hole.getX() - Whirlpool.MOUTH;
    }

    @GameTest(maxTicks = 260)
    public void carneirinhosParado(GameTestHelper helper) {
        int[] most = {0};
        play(helper, 732, Attack.SHEEP, (arena, player, now) -> {
            most[0] = Math.max(most[0], all(arena, SandSheep.class).size());
            if (now < 130 && (now < 70 || player.getHealth() == 20)) return true;
            helper.assertTrue(player.getHealth() <= 16 && most[0] >= 5, "vida " + player.getHealth() + ", carneiros " + most[0]);
            return false;
        });
    }

    /** No meio do vão entre dois, nada encosta. As duas levas vêm do mesmo lado: de lados diferentes, cruzavam-se em cima do jogador. */
    @GameTest(maxTicks = 300)
    public void carneirinhosNoVao(GameTestHelper helper) {
        var sides = new java.util.HashSet<Float>();
        play(helper, 733, Attack.SHEEP, (arena, player, now) -> {
            // A leva mais próxima das que ainda vêm: correr para o vão da outra seria atravessar esta.
            java.util.function.ToDoubleFunction<SandSheep> far = one -> player.position().subtract(one.position()).dot(Vec3.directionFromRotation(0, one.getYRot()));
            var sheep = all(arena, SandSheep.class).stream().filter(one -> far.applyAsDouble(one) > -1.5).min(java.util.Comparator.comparingDouble(far)).orElse(null);
            if (sheep != null) {
                Vec3 ahead = Vec3.directionFromRotation(0, sheep.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x), out = player.position().subtract(sheep.position());
                double off = out.dot(side), want = (Math.floor(off / 4) + 0.5) * 4;
                if (Math.abs(want - off) > 0.05) player.setPos(player.position().add(side.scale(Math.clamp(want - off, -0.25, 0.25))));
            }
            all(arena, SandSheep.class).forEach(one -> sides.add(one.getYRot()));
            if (now < 160) return true;
            helper.assertTrue(player.getHealth() == 20 && sides.size() == 1, "vida " + player.getHealth() + ", lados " + sides);
            return false;
        });
    }

    @GameTest(maxTicks = 300)
    public void cantigaOuvida(GameTestHelper helper) {
        play(helper, 734, Attack.LULLABY, (arena, player, now) -> {
            if (now < 151) return true;
            check(helper, arena, player, 20, 3);
            return false;
        });
    }

    /** Três golpes, o Sino de Mão ou um sino de nota: qualquer um a cala. */
    @GameTest(maxTicks = 300)
    public void cantigaCalada(GameTestHelper helper) {
        var log = new StringBuilder();
        play(helper, 735, Attack.LULLABY, (arena, player, now) -> {
            Sandman boss = boss(arena);
            if (now == 23 || now == 25) SandmanGameTest.hit(arena, player, 1);
            if (now == 26) log.append(boss.attack()).append(' ');
            if (now == 27) SandmanGameTest.hit(arena, player, 1);
            if (now == 28) {
                log.append(boss.isStunned()).append(' ');
                boss.begin(Attack.LULLABY);
            }
            if (now == 70) boss.begin(Attack.LULLABY);
            if (now == 105) {
                BellEffects.ring(arena.level(), player.position(), BellEffects.Source.NOTE_BLOCK);
                log.append(boss.isStunned()).append(' ').append(grains(arena, player));
            }
            if (now < 132) return true;
            helper.assertTrue(log.toString().equals("LULLABY true true 0"), log.toString());
            return false;
        });
    }

    /** Quem tem os olhos limpos recebe o aviso antes; os outros, só na hora. Aqui, quem conta é o relógio do ataque. */
    @GameTest(maxTicks = 100)
    public void avisoAntecipado(GameTestHelper helper) {
        var arena = SandmanGameTest.patio(helper, 736);
        var player = arena.player(helper, 0, 5);
        int[] first = {0, 0};
        WeaverGameTest.ticks(helper, now -> {
            SandmanGameTest.wake(arena, player, now);
            if (now == 25) boss(arena).begin(Attack.LUNGE);
            if (now > 25 && first[0] == 0 && boss(arena).attackTick() > 0) first[0] = now;
            if (now > 25 && first[1] == 0 && boss(arena).act() == Sandman.Act.LUNGE) first[1] = now;
            if (now != 45) return;
            SandmanGameTest.close(arena, player);
            helper.assertTrue(first[0] - 25 >= SandmanRules.EARLY && first[0] - 25 <= SandmanRules.EARLY + 2 && Math.abs(first[1] - first[0]) <= 1, "aviso em " + first[0] + ", gesto em " + first[1]);
            helper.succeed();
        });
    }

    /** Em cima de três blocos: morar no alto não livra dos golpes que não são de chão. */
    private static void perch(GameTestHelper helper, int slot, Attack attack, int until) {
        play(helper, slot, attack, (arena, player, now) -> {
            BlockPos top = arena.floor().offset(0, 3, 5);
            if (now == 0) for (int y = 0; y < 3; y++) arena.level().setBlockAndUpdate(top.below(y), Blocks.STONE.defaultBlockState());
            player.teleportTo(top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5);
            SandmanGameTest.look(player, boss(arena).position());
            player.setOnGround(true);
            if (now < until && player.getHealth() == 20) return true;
            helper.assertTrue(player.getHealth() < 20, "no alto, " + attack + " não o alcança");
            return false;
        });
    }

    @GameTest(maxTicks = 120)
    public void punhadoAlcancaPoleiro(GameTestHelper helper) { perch(helper, 737, Attack.HANDFUL, 26); }

    @GameTest(maxTicks = 120)
    public void estocadaAlcancaPoleiro(GameTestHelper helper) { perch(helper, 738, Attack.LUNGE, 26); }

    @GameTest(maxTicks = 200)
    public void castelinhosAlcancamPoleiro(GameTestHelper helper) { perch(helper, 739, Attack.CASTLES, 95); }

    /** Sair pelo portão no último instante não livra da Cantiga nem da estocada. */
    @GameTest(maxTicks = 260)
    public void sairNoFimNaoLivra(GameTestHelper helper) {
        play(helper, 740, Attack.LULLABY, (arena, player, now) -> {
            if (now == 60) player.setPos(arena.at(0, 1, 18));
            if (now < 75) return true;
            check(helper, arena, player, 20, 2);
            return false;
        });
    }

    /** A torre que brota de novo no mesmo lugar dura os 200 ticks da última vez. */
    @GameTest(maxTicks = 400)
    public void torreRecomecaAContar(GameTestHelper helper) {
        var log = new StringBuilder();
        play(helper, 746, Attack.CASTLES, (arena, player, now) -> {
            player.setHealth(20);
            player.setPos(arena.at(0, 1, 5));
            if (now > 100) boss(arena).stun(5);
            if (now == 245 || now == 300) log.append(arena.level().getBlockState(BlockPos.containing(arena.at(0, 1, 5))).is(SomniumBlocks.SAND_SPIRE)).append(' ');
            if (now < 300) return true;
            helper.assertTrue(log.toString().equals("true false "), log.toString());
            return false;
        });
    }
}
