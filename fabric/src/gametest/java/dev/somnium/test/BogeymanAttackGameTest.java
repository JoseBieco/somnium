package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.boss.bogeyman.ShadowHand;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BogeymanAttackGameTest {
    /** Dá corda e põe o chefe fora do armário, no escuro, neste ponto. */
    static Bogeyman out(NightmareArena arena, ServerPlayer player, double x, double z) {
        BogeymanGameTest.wind(arena, player);
        MusicBoxBlockEntity box = BogeymanGameTest.box(arena);
        dark(arena);
        box.boss().leave(box.hideouts().getFirst());
        box.boss().setPos(arena.at(x, 1, z));
        return box.boss();
    }

    static void dark(NightmareArena arena) { for (var lamp : RoomLayout.LAMPS) GiantLampBlock.set(arena.level(), arena.floor().offset(lamp), false); }

    static float lost(ServerPlayer player) { return player.getMaxHealth() - player.getHealth(); }

    /** Do armário oeste, para o leste. */
    @GameTest(maxTicks = 200)
    public void bote(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 350);
        var target = arena.player(helper, -6, 0);
        var beyond = arena.player(helper, 1, 0);
        var aside = arena.player(helper, -5, 3);
        float[] early = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now < 5) return;
            var box = BogeymanGameTest.box(arena);
            if (now == 5) {
                BogeymanGameTest.wind(arena, target);
                for (int y = 1; y <= 3; y++) arena.level().removeBlock(arena.floor().offset(-7, y, 0), false); // o abajur ficaria no caminho
                box.boss().enter(box.hideouts().get(3));
                box.boss().begin(Attack.LUNGE);
            }
            if (now == 34) early[0] = lost(target);
            if (now != 60) return;
            String got = early[0] + " no aviso; " + lost(target) + ", " + lost(beyond) + ", " + lost(aside);
            boolean inside = RoomLayout.isInside(box.center(), box.boss().position()) && !box.boss().isHidden();
            BogeymanGameTest.close(arena, target, beyond, aside);
            helper.assertTrue(got.equals("0.0 no aviso; 8.0, 0.0, 0.0") && inside, got + ", no quarto " + inside);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void boteNaoAtravessaParede(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 351);
        var target = arena.player(helper, 6, 5);
        var hidden = arena.player(helper, 1, 5);
        for (int x = 3; x <= 4; x++) for (int y = 1; y <= 6; y++) for (int z = 2; z <= 8; z++) arena.level().setBlockAndUpdate(arena.floor().offset(x, y, z), Blocks.STONE.defaultBlockState());
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = out(arena, target, 9, 5);
                target.setPos(arena.at(6, 1, 5));
                boss.begin(Attack.LUNGE);
            }
            if (now != 50) return;
            double x = BogeymanGameTest.box(arena).boss().getX() - arena.at(0, 0, 0).x;
            float hurt = lost(hidden), first = lost(target);
            BogeymanGameTest.close(arena, target, hidden);
            helper.assertTrue(first == 8 && hurt == 0 && x > 5, "alvo " + first + ", atrás da parede " + hurt + ", chefe em x " + x);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void varrida(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 352);
        var front = arena.player(helper, 0, 9.4);
        var back = arena.player(helper, 0, 0.5);
        var shield = arena.player(helper, 1.5, 9.2);
        float[] early = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = out(arena, front, 0, 5);
                front.setPos(arena.at(0, 1, 9.3));
                back.setPos(arena.at(0, 1, 0.5));
                boss.begin(Attack.SWEEP);
            }
            WeaverPhaseOneGameTest.shield(shield, arena.at(0, 3, 5));
            if (now == 24) early[0] = lost(front);
            if (now != 30) return;
            String got = early[0] + "; " + lost(front) + ", " + lost(back) + ", " + lost(shield);
            BogeymanGameTest.close(arena, front, back, shield);
            helper.assertTrue(got.equals("0.0; 6.0, 0.0, 0.0"), got);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void maos(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 353);
        var player = arena.player(helper, 0, 5);
        int[] most = {0}, first = {0}, last = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = out(arena, player, -10, 10);
                player.setPos(arena.at(0, 1, 1));
                boss.begin(Attack.HANDS);
            }
            if (now < 5) return;
            int count = hands(arena).size();
            if (count > 0) { if (first[0] == 0) first[0] = now; last[0] = now; }
            most[0] = Math.max(most[0], count);
            if (now == 60) helper.assertTrue(lost(player) >= 5 && lost(player) % 5 == 0, "as mãos tiraram " + lost(player));
            if (now == 50) BogeymanGameTest.box(arena).boss().setNoAi(true); // para não começar outro ataque
            if (now != 110) return;
            float total = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(most[0] == 3 && first[0] >= 34 && first[0] <= 36 && last[0] - first[0] <= 60 && total <= 15, most[0] + " mãos de " + first[0] + " a " + last[0] + ", dano " + total);
            helper.succeed();
        });
    }

    private static List<ShadowHand> hands(NightmareArena arena) { return arena.level().getEntitiesOfClass(ShadowHand.class, new AABB(arena.floor()).inflate(30)); }

    @GameTest(maxTicks = 300)
    public void maosParamNaLuz(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 354);
        var player = arena.player(helper, 0, 11);
        double[] farthest = {-99};
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                var boss = out(arena, player, -10, 10);
                arena.level().setBlockAndUpdate(arena.floor().offset(0, 1, 11), Blocks.TORCH.defaultBlockState()); // luz 8 ou mais a até 6 blocos dela
                boss.begin(Attack.HANDS);
            }
            if (now == 50) BogeymanGameTest.box(arena).boss().setNoAi(true);
            for (ShadowHand hand : hands(arena)) farthest[0] = Math.max(farthest[0], hand.getZ() - arena.at(0, 0, 0).z);
            if (now != 110) return;
            float hurt = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(hurt == 0 && farthest[0] > 1 && farthest[0] < 6, "chegaram a z " + farthest[0] + ", dano " + hurt);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void sopro(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 355);
        var player = arena.player(helper, 5, -11);
        BlockPos near = arena.floor().offset(1, 1, 5), far = arena.floor().offset(2, 1, 5);
        WeaverGameTest.ticks(helper, now -> {
            var level = arena.level();
            if (now == 5) {
                var boss = out(arena, player, -5, 5);
                for (var lamp : RoomLayout.LAMPS) GiantLampBlock.set(level, arena.floor().offset(lamp), true);
                level.setBlockAndUpdate(near, Blocks.TORCH.defaultBlockState());
                level.setBlockAndUpdate(far, Blocks.TORCH.defaultBlockState());
                boss.begin(Attack.BREATH);
            }
            if (now == 33) helper.assertTrue(BogeymanGameTest.lit(arena) == 6, "apagou no aviso");
            if (now != 38) return;
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < 6; i++) if (!level.getBlockState(arena.floor().offset(RoomLayout.LAMPS.get(i))).getValue(GiantLampBlock.LIT)) out.add(i);
            int torches = level.getEntitiesOfClass(ItemEntity.class, new AABB(near).inflate(4)).stream().filter(item -> item.getItem().is(Items.TORCH)).mapToInt(item -> item.getItem().getCount()).sum();
            boolean kept = level.getBlockState(far).is(Blocks.TORCH), gone = level.getBlockState(near).isAir();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(out.equals(List.of(2, 4)) && torches == 1 && kept && gone, "apagou " + out + ", caíram " + torches + " tochas, a 6 sumiu " + gone + ", a 7 ficou " + kept);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 2200)
    public void ritmo(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 356);
        var player = arena.player(helper, 5, 5);
        List<Integer> attacks = new ArrayList<>();
        List<Attack> kinds = new ArrayList<>();
        int[] hidden = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now < 5) return;
            if (now > 5 && BogeymanGameTest.box(arena) == null) return; // já falhou e fechou
            if (now == 5) BogeymanGameTest.wind(arena, player);
            var boss = BogeymanGameTest.box(arena).boss();
            if (now == 1000) boss.setHealth(80);
            if (boss.isHidden()) hidden[0]++;
            if (boss.attack() != null && boss.attackTick() == 0) { attacks.add(now); kinds.add(boss.attack()); }
            if (now < 2000) return;
            List<Integer> before = new ArrayList<>(), after = new ArrayList<>();
            for (int i = 1; i < attacks.size(); i++) (attacks.get(i) < 1000 ? before : after).add(attacks.get(i) - attacks.get(i - 1));
            after.removeFirst(); // começou com mais de metade da vida
            BogeymanGameTest.close(arena, player);
            System.out.println("MEDE ritmo " + before + " e " + after + ", escondido por " + hidden[0] + ", " + kinds);
            helper.assertTrue(before.stream().allMatch(gap -> gap >= 70 && gap <= 200) && before.contains(70) && after.stream().allMatch(gap -> gap >= 50 && gap <= 200) && after.stream().anyMatch(gap -> gap <= 51), "intervalos " + before + " e " + after);
            helper.assertTrue(java.util.EnumSet.copyOf(kinds).size() >= 7 && java.util.stream.IntStream.range(1, kinds.size()).noneMatch(i -> kinds.get(i) == kinds.get(i - 1)) && hidden[0] > 200 && hidden[0] < 1500, "ataques " + kinds + ", escondido por " + hidden[0]);
            helper.succeed();
        });
    }

    /** Diante da porta, ele termina de entrar: o ataque seguinte não o segura do lado de fora. */
    @GameTest(maxTicks = 700)
    public void entraSemSeInterromper(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 359);
        var player = arena.player(helper, 0, 9);
        int[] out = {0, 0, 0};
        boolean[] peeking = {false}, lunging = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now < 5) return;
            var box = BogeymanGameTest.box(arena);
            if (box == null) return; // já falhou e fechou
            if (now == 5) {
                for (int y = 1; y <= 6; y++) arena.level().setBlock(arena.floor().offset(0, y, 9), Blocks.STONE.defaultBlockState(), 2);
                BogeymanGameTest.wind(arena, player);
            }
            player.setPos(arena.at(0, 7, 9));
            var boss = box.boss();
            if (now == 6) {
                boss.setHealth(boss.getMaxHealth() / 3); // na metade final os ataques quase se emendam
                boss.leave(box.hideouts().getFirst());
                boss.begin(Attack.BREATH);
            }
            if (now < 7) return;
            out[0] = boss.isHidden() ? 0 : out[0] + 1;
            out[1] = Math.max(out[1], out[0]);
            boolean lunge = boss.isHidden() && boss.attack() != null && boss.attack() != Attack.SEEK;
            if (lunge && !lunging[0]) {
                if (!peeking[0]) out[2] = -1000; // a fresta tem de vir antes
                out[2]++;
            }
            lunging[0] = lunge;
            peeking[0] = boss.inside() != null && boss.inside().isPeeking();
            if (now < 600) return;
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(out[1] < 320 && out[2] > 0, "fora por " + out[1] + " ticks seguidos, ataques de dentro " + out[2]);
            helper.succeed();
        });
    }

    /** No alto de uma torre: ele não trava embaixo dela, e volta ao armário. */
    @GameTest(maxTicks = 500)
    public void alvoNaTorre(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 357);
        for (int y = 1; y <= 6; y++) arena.level().setBlockAndUpdate(arena.floor().offset(4, y, 4), Blocks.STONE.defaultBlockState());
        var player = arena.player(helper, 4, 4);
        player.setPos(arena.at(4, 7, 4));
        int[] still = {0}, worst = {0}, hidden = {0};
        Vec3[] anchor = {Vec3.ZERO};
        WeaverGameTest.ticks(helper, now -> {
            if (now < 5) return;
            if (now > 5 && BogeymanGameTest.box(arena) == null) return; // já falhou e fechou
            if (now == 5) BogeymanGameTest.wind(arena, player);
            var boss = BogeymanGameTest.box(arena).boss();
            if (boss.isHidden()) hidden[0]++;
            still[0] = boss.isHidden() || boss.position().distanceTo(anchor[0]) > 0.5 ? 0 : still[0] + 1;
            if (still[0] == 0) anchor[0] = boss.position();
            worst[0] = Math.max(worst[0], still[0]);
            if (now < 405) return;
            float hurt = lost(player);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(worst[0] <= 90 && hidden[0] > 100, "parado por " + worst[0] + ", escondido por " + hidden[0] + ", feriu " + hurt);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void cercadoDeBlocos(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 358);
        var player = arena.player(helper, 10, 10);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                out(arena, player, -4, 5);
                for (int x = -6; x <= -2; x++) for (int z = 3; z <= 7; z++) for (int y = 1; y <= 6; y++)
                    if (x == -6 || x == -2 || z == 3 || z == 7 || y == 6) arena.level().setBlockAndUpdate(arena.floor().offset(x, y, z), Blocks.OBSIDIAN.defaultBlockState());
            }
            if (now < 6) return;
            Vec3 at = BogeymanGameTest.box(arena).boss().position().subtract(arena.at(0, 0, 0));
            boolean free = BogeymanGameTest.box(arena).boss().isHidden() || at.x < -6 || at.x > -2 || at.z < 3 || at.z > 7;
            if (!free && now < 90) return;
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(free, "ainda preso em " + at);
            helper.succeed();
        });
    }

    /** Do alto, onde ele não alcança, nem na luz ele se fere. */
    @GameTest(maxTicks = 100)
    public void daTorreNaoFere(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 360);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                out(arena, player, -4, 9).setNoAi(true);
                arena.level().setBlockAndUpdate(arena.floor().offset(-4, 1, 9), Blocks.LIGHT.defaultBlockState());
            }
            if (now != 15 || BogeymanGameTest.box(arena) == null) return;
            var boss = BogeymanGameTest.box(arena).boss();
            boss.getAttribute(Attributes.ARMOR).setBaseValue(0);
            player.setPos(arena.at(-4, 6, 7));
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 10);
            float above = boss.getMaxHealth() - boss.getHealth();
            player.setPos(arena.at(-4, 1, 7));
            boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 10);
            float both = boss.getMaxHealth() - boss.getHealth();
            arena.level().removeBlock(arena.floor().offset(-4, 1, 9), false);
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(above == 0 && both == 10, "de cima tirou " + above + ", com o golpe do chão " + both);
            helper.succeed();
        });
    }

    /** Um tapete ou uma parede na frente de cada esconderijo não o deixa do lado de fora. */
    @GameTest(maxTicks = 500)
    public void bocasTapadas(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 361);
        var player = arena.player(helper, 0, 9);
        int[] hidden = {0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now < 5 || hidden[0] > 0) return;
            var box = BogeymanGameTest.box(arena);
            if (box == null) return; // já falhou e fechou
            if (now == 5) {
                out(arena, player, 0, 6);
                for (int i = 0; i < 5; i++) {
                    BlockPos mouth = BlockPos.containing(box.hideouts().get(i).mouth());
                    arena.level().setBlockAndUpdate(mouth, (i % 2 == 0 ? Blocks.MOSS_CARPET : Blocks.OBSIDIAN).defaultBlockState());
                }
            }
            if (box.boss().isHidden()) hidden[0] = now;
            if (hidden[0] == 0 && now < 450) return;
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(hidden[0] > 0, "nunca se escondeu");
            helper.succeed();
        });
    }

    /** Virado para as mãos, e não para ele, o escudo segura cada uma com um golpe só. */
    @GameTest(maxTicks = 200)
    public void escudoContraMaos(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 362);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            if (now < 5) return;
            if (now == 5) {
                var boss = out(arena, player, 0, 11);
                player.setPos(arena.at(0, 1, 1));
                boss.begin(Attack.HANDS);
            }
            WeaverPhaseOneGameTest.shield(player, arena.at(0, 1, -5));
            if (now == 50) BogeymanGameTest.box(arena).boss().setNoAi(true);
            if (now != 110) return;
            float hurt = lost(player);
            int worn = player.getOffhandItem().getDamageValue();
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(hurt == 0 && worn >= 6 && worn <= 18, "tiraram " + hurt + ", o escudo gastou " + worn); // 6 por golpe, até três mãos
            helper.succeed();
        });
    }
}
