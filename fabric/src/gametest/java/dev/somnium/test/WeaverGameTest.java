package dev.somnium.test;

import java.util.function.IntConsumer;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.enchantment.SomniumEnchantments;
import dev.somnium.item.DreamHourglass;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class WeaverGameTest {
    static NightmareWeaver boss(NightmareArena arena, float health, float max) { return NightmareWeaver.wake(arena.level(), arena.floor(), health, max); }

    /** Espera a arena carregar e chama {@code each} com 0, 1, 2... */
    static void ticks(GameTestHelper helper, IntConsumer each) {
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] >= 10) each.accept(tick[0] - 10);
        });
    }

    static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    @GameTest(maxTicks = 700)
    public void orbita(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 70);
        var boss = boss(arena, 350, 350);
        Vec3[] before = {boss.position()};
        int[] still = {0};
        ticks(helper, tick -> { for (int now = tick * 10; now < tick * 10 + 10; now++) {
            // Dez ticks do chefe por tick do teste: seis mil não precisam de cinco minutos.
            if (now % 10 != 0) {
                boss.tickCount++;
                boss.tick();
            }
            helper.assertTrue(boss.isAlive(), "sumiu no tick " + now);
            double from = flat(boss.position(), arena.at(0, 0, 0)), up = boss.getY() - arena.at(0, 1, 0).y;
            if (now > 60) helper.assertTrue(from <= 11 && up >= 6 && up <= 8, "a " + from + " do centro e " + up + " de altura");
            still[0] = boss.position().distanceTo(before[0]) < 0.05 ? still[0] + 1 : 0;
            before[0] = boss.position();
            helper.assertTrue(still[0] < 20, "parado em " + boss.position());
            if (now < 6000) continue;
            arena.close();
            helper.succeed();
            return;
        } });
    }

    @GameTest(maxTicks = 100)
    public void imune(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 71);
        var boss = boss(arena, 350, 350);
        var player = arena.player(helper, 5, 0);
        ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            boolean effects = boss.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100), null) || boss.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100), null);
            boolean other = boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100), null);
            boss.causeFallDamage(50, 1, level.damageSources().fall());
            Vec3 speed = boss.getDeltaMovement();
            boss.knockback(5, 1, 0, level.damageSources().playerAttack(player), 1, false);
            var boat = EntityTypes.OAK_BOAT.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            boat.setPos(boss.position());
            boolean rides = boss.startRiding(boat);
            String got = "efeitos " + effects + ", outro " + other + ", vida " + boss.getHealth() + ", empurrado " + !speed.equals(boss.getDeltaMovement()) + ", barco " + rides + ", portal " + boss.canUsePortal(false) + ", parede " + boss.isInWall() + ", empurrável " + boss.isPushable();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(got.equals("efeitos false, outro true, vida 350.0, empurrado false, barco false, portal false, parede false, empurrável false"), got);
            helper.succeed();
        });
    }

    static ItemStack awakened(GameTestHelper helper, net.minecraft.world.item.Item item) {
        var stack = new ItemStack(item);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(SomniumEnchantments.AWAKENING), 5);
        return stack;
    }

    /** Um golpe cheio da mão principal, sem crítico. */
    static float hit(ServerPlayer player, NightmareWeaver boss, ItemStack weapon) {
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        for (int i = 0; i < 25; i++) player.doTick();
        boss.damageCooldownTime = 0;
        float before = boss.getHealth();
        player.attack(boss);
        return before - boss.getHealth();
    }

    static void near(GameTestHelper helper, String what, double got, double wanted) { helper.assertTrue(Math.abs(got - wanted) < 0.03, what + ": " + got + ", e não " + wanted); }

    @GameTest(maxTicks = 100)
    public void danoDeVigilia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 72);
        var boss = boss(arena, 350, 350);
        var player = arena.player(helper, 2, 0);
        ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            float flying = hit(player, boss, new ItemStack(Items.DIAMOND_SWORD));
            boss.open(1000, arena.at(0, 2.5, 0), false);
            float diamond = hit(player, boss, new ItemStack(Items.DIAMOND_SWORD));
            float wakefulness = hit(player, boss, new ItemStack(WakefulnessItems.SWORD));
            float diamondAwakened = hit(player, boss, awakened(helper, Items.DIAMOND_SWORD));
            float both = hit(player, boss, awakened(helper, WakefulnessItems.SWORD));
            float[] arrows = new float[2];
            var bows = new ItemStack[] {new ItemStack(Items.BOW), awakened(helper, Items.BOW)};
            for (int i = 0; i < 2; i++) {
                boss.damageCooldownTime = 0;
                float before = boss.getHealth();
                boss.hurtServer(level, level.damageSources().arrow(new Arrow(level, player, new ItemStack(Items.ARROW), bows[i]), player), 8);
                arrows[i] = before - boss.getHealth();
            }
            TestPlayers.leave(player);
            arena.close();
            near(helper, "diamante", diamond, 6.30);
            near(helper, "em voo", flying, 1.75 * (1 - (6 - 1.75 / 2) / 25)); // um quarto do golpe, antes da armadura
            near(helper, "Vigília", wakefulness, 8.18);
            near(helper, "Diamante com Despertar", diamondAwakened, 8.18);
            near(helper, "Vigília com Despertar", both, 8.18);
            near(helper, "flecha comum", arrows[0], 8 * (1 - (6 - 4.0) / 25));
            near(helper, "flecha com Despertar", arrows[1], 10 * (1 - 1.2 / 25));
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 250)
    public void golpeEnorme(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 73);
        var boss = boss(arena, 350, 350);
        var source = arena.level().damageSources().generic();
        ticks(helper, now -> {
            boss.damageCooldownTime = 0;
            if (now == 5) boss.hurtServer(arena.level(), source, 5000);
            if (now == 5) near(helper, "primeiro", boss.getHealth(), 227.5);
            if (now > 5 && now < 40) helper.assertTrue(!boss.hurtServer(arena.level(), source, 5000) && boss.phase() == 2, "apanhou na transição, no tick " + now);
            if (now == 50) boss.hurtServer(arena.level(), source, 5000);
            if (now == 50) helper.assertTrue(Math.abs(boss.getHealth() - 105) < 0.03 && boss.phase() == 3, "segundo: " + boss.getHealth());
            if (now == 51) boss.hurtServer(arena.level(), source, 5000);
            if (now < 52) return;
            boolean dead = boss.isDeadOrDying();
            arena.close();
            helper.assertTrue(dead, "sobreviveu ao terceiro com " + boss.getHealth());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void deLonge(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 74);
        var boss = boss(arena, 350, 350);
        var player = arena.player(helper, 0, 0);
        ticks(helper, now -> {
            if (now != 5) return;
            var level = arena.level();
            float[] lost = new float[2];
            for (int i = 0; i < 2; i++) {
                player.setPos(arena.at(i == 0 ? 29 : 27, 1, 0));
                boss.damageCooldownTime = 0;
                float before = boss.getHealth();
                boss.hurtServer(level, level.damageSources().arrow(new Arrow(EntityTypes.ARROW, level), player), 8);
                lost[i] = before - boss.getHealth();
            }
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(lost[0] == 0 && lost[1] > 1, "a 29: " + lost[0] + ", a 27: " + lost[1]);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void ampulhetaNaoPrende(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 75);
        var boss = boss(arena, 350, 350);
        var player = arena.player(helper, 0, 0);
        double[] most = {0};
        Vec3[] before = {Vec3.ZERO};
        ticks(helper, now -> {
            if (now == 30) {
                player.setPos(boss.position());
                ((DreamHourglass) SomniumItems.DREAM_HOURGLASS).use(arena.level(), giving(player), InteractionHand.MAIN_HAND);
            }
            if (now > 32) most[0] = Math.max(most[0], boss.position().distanceTo(before[0]));
            before[0] = boss.position();
            if (now < 40) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(most[0] > 0.25, "andou só " + most[0] + " por tick");
            helper.succeed();
        });
    }

    private static ServerPlayer giving(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_HOURGLASS));
        return player;
    }

    @GameTest(maxTicks = 100)
    public void barraESalvamento(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 76);
        var boss = boss(arena, 350, 350);
        var player = arena.player(helper, 0, 0);
        ticks(helper, now -> {
            if (now == 5) player.setPos(arena.at(47.9, 1, 0));
            if (now == 8) helper.assertTrue(boss.watchers().contains(player), "sem barra a 48");
            if (now == 8) player.setPos(arena.at(49, 1, 0));
            if (now == 11) helper.assertTrue(boss.watchers().isEmpty(), "barra a 49");
            if (now == 11) player.setPos(arena.at(5, 1, 0));
            if (now != 14) return;
            helper.assertTrue(boss.watchers().size() == 1, "a barra não voltou");
            boolean saves = SomniumEntities.NIGHTMARE_WEAVER.canSerialize();
            boss.discard();
            int left = boss.watchers().size();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(!saves && left == 0, "salva: " + saves + ", barras depois de sumir: " + left);
            helper.succeed();
        });
    }
}
