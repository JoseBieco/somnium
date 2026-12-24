package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.GrabbingArm;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.boss.bogeyman.ThrownHanger;
import dev.somnium.registry.SomniumEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os ataques da segunda rodada: o aviso não fere, o efeito vem, e a resposta certa funciona. */
public class BogeymanTricksGameTest {
    private static float lost(ServerPlayer player) { return BogeymanAttackGameTest.lost(player); }

    private static <T extends Entity> List<T> near(NightmareArena arena, Class<T> type) { return arena.level().getEntitiesOfClass(type, new AABB(arena.floor()).inflate(30)); }

    /** Luta começada, no escuro, com o chefe dentro deste esconderijo. */
    private static Bogeyman in(NightmareArena arena, ServerPlayer player, int hideout) {
        BogeymanGameTest.wind(arena, player);
        BogeymanAttackGameTest.dark(arena);
        var box = BogeymanGameTest.box(arena);
        box.boss().enter(box.hideouts().get(hideout));
        return box.boss();
    }

    /** O cliente andaria com a velocidade que o servidor manda; aqui, quem anda é o teste. */
    private static void drag(NightmareArena arena, ServerPlayer player) {
        if (near(arena, GrabbingArm.class).stream().anyMatch(GrabbingArm::isHolding)) player.setPos(player.position().add(player.getDeltaMovement().multiply(1, 0, 1)));
    }

    @GameTest(maxTicks = 200)
    public void puxao(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 410);
        var player = arena.player(helper, 0, 2);
        float[] early = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                in(arena, player, 4).begin(Attack.GRAB);
                player.setPos(arena.at(0, 1, 2));
            }
            if (now == 20) helper.assertTrue(BogeymanGameTest.box(arena).hideouts().get(4).mood() == Hideout.Mood.STIR, "a colcha não estufou na frente");
            if (now == 34) early[0] = lost(player);
            if (now > 34) drag(arena, player);
            if (now == 80) BogeymanGameTest.box(arena).boss().setNoAi(true);
            if (now != 82) return;
            float hurt = lost(player);
            double z = player.getZ() - arena.at(0, 0, 0).z;
            boolean out = !BogeymanGameTest.box(arena).boss().isHidden();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(early[0] == 0 && hurt == 6 && z < -3 && out, "aviso " + early[0] + ", dano " + hurt + ", arrastado até z " + z + ", saiu " + out);
            helper.succeed();
        });
    }

    /** Golpe no braço, à esquerda, e chão aceso, à direita: nenhum dos dois perde vida. */
    private static void escape(GameTestHelper helper, int slot, int x, boolean light) {
        var arena = BogeymanGameTest.room(helper, slot);
        var player = arena.player(helper, x, -7);
        boolean[] held = {false};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                in(arena, player, 4).begin(Attack.GRAB);
                player.setPos(arena.at(x, 1, -5));
                if (!light) for (int y = 1; y <= 3; y++) arena.level().removeBlock(arena.floor().offset(x, y, -8), false);
            }
            if (now == 20) helper.assertTrue(BogeymanGameTest.box(arena).hideouts().get(4).mood() == (x > 0 ? Hideout.Mood.STIR_LEFT : Hideout.Mood.STIR_RIGHT), "estufou do lado errado: " + BogeymanGameTest.box(arena).hideouts().get(4).mood());
            var arms = near(arena, GrabbingArm.class);
            if (!held[0] && !arms.isEmpty() && arms.getFirst().isHolding()) {
                held[0] = true;
                if (light) arena.level().setBlockAndUpdate(arena.floor().offset(x, 1, -4), Blocks.TORCH.defaultBlockState());
                else arms.getFirst().hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1);
            }
            if (light && held[0]) player.setPos(arena.at(x, 1, -5)); // finca o pé até a luz chegar
            if (now != 75) return;
            float hurt = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(held[0] && arms.isEmpty() && hurt == 0, "agarrou " + held[0] + ", braços " + arms.size() + ", dano " + hurt);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void golpeSoltaDoPuxao(GameTestHelper helper) { escape(helper, 411, -6, false); }

    @GameTest(maxTicks = 200)
    public void luzSoltaDoPuxao(GameTestHelper helper) { escape(helper, 412, 6, true); }

    @GameTest(maxTicks = 200)
    public void caixaSurpresa(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 413);
        var still = arena.player(helper, 4, 4);
        var away = arena.player(helper, 9, 9);
        float[] early = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                in(arena, still, 0).begin(Attack.JACK);
                still.setPos(arena.at(4, 1, 4));
            }
            if (now == 15) helper.assertTrue(BogeymanGameTest.box(arena).hideouts().getFirst().mood() == Hideout.Mood.STIR, "a tampa não mexeu");
            if (now == 44) early[0] = lost(still);
            if (now == 70) BogeymanGameTest.box(arena).boss().setNoAi(true);
            if (now != 72) return;
            Vec3 at = BogeymanGameTest.box(arena).boss().position().subtract(arena.at(4, 1, 4));
            String got = early[0] + "; " + lost(still) + ", " + lost(away);
            BogeymanGameTest.close(arena, still, away);
            helper.assertTrue(got.equals("0.0; 7.0, 0.0") && at.length() < 1.5, got + ", caiu a " + at);
            helper.succeed();
        });
    }

    /** Fere na ida e na volta; de lado, não acerta. */
    @GameTest(maxTicks = 200)
    public void cabides(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 414);
        var front = arena.player(helper, 0, 11);
        var side = arena.player(helper, 10, 5);
        int[] most = {0};
        float[] early = {0}, once = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = BogeymanAttackGameTest.out(arena, front, 0, 2);
                front.setPos(arena.at(0, 1, 7));
                boss.begin(Attack.HANGERS);
            }
            most[0] = Math.max(most[0], near(arena, ThrownHanger.class).size());
            if (now == 28) early[0] = lost(front);
            if (now == 45) once[0] = lost(front);
            if (now == 50) BogeymanGameTest.box(arena).boss().setNoAi(true);
            if (now != 85) return;
            String got = most[0] + " cabides; " + early[0] + ", " + once[0] + ", " + lost(front) + "; de lado " + lost(side) + "; no ar " + near(arena, ThrownHanger.class).size();
            BogeymanGameTest.close(arena, front, side);
            helper.assertTrue(got.equals("3 cabides; 0.0, 4.0, 8.0; de lado 0.0; no ar 0"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void golpeDerrubaCabide(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 415);
        var player = arena.player(helper, 0, 12);
        int[] felled = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = BogeymanAttackGameTest.out(arena, player, 0, 3);
                player.setPos(arena.at(0, 1, 12));
                boss.begin(Attack.HANGERS);
            }
            for (ThrownHanger hanger : near(arena, ThrownHanger.class)) if (hanger.isPickable() && hanger.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1)) felled[0]++;
            if (now != 60) return;
            float hurt = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(felled[0] == 3 && hurt == 0, "derrubou " + felled[0] + ", dano " + hurt);
            helper.succeed();
        });
    }

    /** No escuro, o tombo fere; no chão aceso, é ele quem fica atordoado, e quem saiu de baixo não leva nada. */
    private static void drop(GameTestHelper helper, int slot, boolean lit, String expected) {
        var arena = BogeymanGameTest.room(helper, slot);
        var player = arena.player(helper, 0, 4);
        double[] top = {0};
        float[] early = {0};
        boolean[] stunned = {false};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = BogeymanAttackGameTest.out(arena, player, 3, 9);
                player.setPos(arena.at(0, 1, 4));
                if (lit) arena.level().setBlockAndUpdate(arena.floor().offset(0, 1, 3), Blocks.TORCH.defaultBlockState());
                boss.begin(Attack.CEILING);
            }
            if (now < 6 || BogeymanGameTest.box(arena) == null) return;
            var boss = BogeymanGameTest.box(arena).boss();
            top[0] = Math.max(top[0], boss.getY() - arena.at(0, 1, 0).y);
            stunned[0] |= boss.isStunned();
            if (now == 82) {
                early[0] = lost(player);
                if (lit) player.setPos(arena.at(5, 1, 4));
            }
            if (now == 100) boss.setNoAi(true);
            if (now != 102) return;
            double height = boss.getY() - arena.at(0, 1, 0).y;
            String got = early[0] + ", " + lost(player) + ", " + stunned[0];
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(got.equals(expected) && top[0] > 7.5 && height < 0.1, got + ", subiu " + top[0] + ", parou a " + height);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void doTeto(GameTestHelper helper) { drop(helper, 416, false, "0.0, 9.0, false"); }

    @GameTest(maxTicks = 200)
    public void doTetoNaLuz(GameTestHelper helper) { drop(helper, 417, true, "0.0, 0.0, true"); }

    /** Um só tem os botões dele. Trancar um falso não muda nada; trancar o verdadeiro o derruba. */
    @GameTest(maxTicks = 300)
    public void escondeEsconde(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 418);
        var player = arena.player(helper, 0, 5);
        List<Attack> seeks = new ArrayList<>();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now < 5) return;
            MusicBoxBlockEntity box = BogeymanGameTest.box(arena);
            if (box == null) return;
            if (now == 5) {
                BogeymanAttackGameTest.out(arena, player, 5, 5);
                box.boss().setHealth(230);
            }
            var boss = box.boss();
            if (boss.attack() == Attack.SEEK && boss.attackTick() == 0) seeks.add(Attack.SEEK);
            if (boss.attack() == Attack.SEEK && boss.attackTick() == 30) {
                long real = box.hideouts().stream().filter(hideout -> hideout.mood() == Hideout.Mood.PEEK).count(), fake = box.hideouts().stream().filter(hideout -> hideout.mood() == Hideout.Mood.FAKE).count();
                Hideout his = boss.inside(), other = box.hideouts().stream().filter(hideout -> hideout != his).findFirst().orElseThrow();
                other.shut();
                boolean still = boss.isHidden() && boss.attack() == Attack.SEEK;
                his.shut();
                boolean down = boss.isStunned() && !boss.isHidden() && box.hideouts().stream().noneMatch(hideout -> hideout.mood() == Hideout.Mood.FAKE);
                BogeymanGameTest.close(arena, player);
                helper.assertTrue(real == 1 && fake == 4 && still && down && seeks.size() == 1, real + " verdadeiro, " + fake + " falsos, o falso o deixou " + still + ", o verdadeiro o derrubou " + down);
                helper.succeed();
            }
        });
    }

    /** Sem resposta, o Bote que encerra o Esconde-esconde tira 12, 100 ticks depois. */
    @GameTest(maxTicks = 300)
    public void escondeEscondeAteOFim(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 419);
        var player = arena.player(helper, 6, 3);
        float[] early = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                in(arena, player, 1);
                for (int y = 1; y <= 3; y++) arena.level().removeBlock(arena.floor().offset(7, y, 0), false);
                player.setPos(arena.at(6, 1, 0));
                BogeymanGameTest.box(arena).boss().begin(Attack.SEEK);
            }
            if (now == 103) early[0] = lost(player);
            if (now != 118) return;
            float hurt = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(early[0] == 0 && hurt == 12, "antes " + early[0] + ", depois " + hurt);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void quartoAceso(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 420);
        var player = arena.player(helper, 0, 5);
        int[] left = {0};
        WeaverGameTest.ticks(helper, now -> {
            var level = arena.level();
            player.doTick(); // os efeitos só correm com ele
            if (now == 5) {
                BogeymanGameTest.wind(arena, player);
                BogeymanGameTest.box(arena).boss().setNoAi(true);
            }
            if (now == 8) {
                helper.assertFalse(player.hasEffect(SomniumEffects.COURAGE), "Coragem com dois acesos");
                for (var lamp : RoomLayout.LAMPS) GiantLampBlock.set(level, arena.floor().offset(lamp), true);
            }
            if (now == 60) {
                helper.assertTrue(player.hasEffect(SomniumEffects.COURAGE) && RoomLayout.LAMPS.stream().allMatch(lamp -> level.getBlockState(arena.floor().offset(lamp).above(2)).getValue(GiantLampBlock.GOLDEN)), "os seis acesos não deram Coragem");
                var boss = BogeymanGameTest.box(arena).boss();
                boss.strike(level, player, Attack.SWEEP);
                float taken = lost(player);
                boss.hide(false);
                boss.stun(5);
                boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
                boss.hurtServer(level, level.damageSources().playerAttack(player), 10);
                helper.assertTrue(Math.abs(taken - 4.8) < 0.01 && Math.abs(boss.getMaxHealth() - boss.getHealth() - 13) < 0.01, "levou " + taken + " e tirou " + (boss.getMaxHealth() - boss.getHealth()));
                GiantLampBlock.set(level, arena.floor().offset(RoomLayout.LAMPS.getFirst()), false);
            }
            if (now > 60 && player.hasEffect(SomniumEffects.COURAGE)) left[0] = now - 60;
            if (now != 190) return;
            boolean plain = RoomLayout.LAMPS.stream().noneMatch(lamp -> level.getBlockState(arena.floor().offset(lamp).above(2)).getValue(GiantLampBlock.GOLDEN));
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(left[0] >= 70 && left[0] <= 101 && plain, "durou mais " + left[0] + ", apagou o dourado " + plain);
            helper.succeed();
        });
    }

    /** Se a luta acaba com ele no ar, nada fica para trás. */
    @GameTest(maxTicks = 200)
    public void morreNoAr(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 421);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) BogeymanAttackGameTest.out(arena, player, 3, 5).begin(Attack.CEILING);
            if (now == 50) BogeymanGameTest.box(arena).boss().kill(arena.level());
            if (now == 80) helper.assertTrue(BogeymanGameTest.bosses(arena).getFirst().getY() < arena.at(0, 1.1, 0).y, "o corpo ficou no ar");
            if (now != 125) return;
            boolean gone = BogeymanGameTest.bosses(arena).isEmpty();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(gone, "o corpo ficou");
            helper.succeed();
        });
    }

    /** Com o alvo ao alcance de todas, ele reveza entre armário, cama e baú. */
    @GameTest(maxTicks = 1200)
    public void revezaAsSaidas(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 429);
        var player = arena.player(helper, 0, 0);
        List<Attack> ways = new ArrayList<>();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) in(arena, player, 1);
            if (now <= 5 || ways.size() == 6) return;
            player.setHealth(20);
            player.setPos(arena.at(0, 1, 0));
            var boss = BogeymanGameTest.box(arena).boss();
            if (boss.attack() != null) {
                ways.add(boss.attack());
                boss.enter(BogeymanGameTest.box(arena).hideouts().get(1));
            }
            if (ways.size() < 6) return;
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(ways.equals(List.of(Attack.LUNGE, Attack.GRAB, Attack.JACK, Attack.LUNGE, Attack.GRAB, Attack.JACK)), "saídas: " + ways);
            helper.succeed();
        });
    }
}
