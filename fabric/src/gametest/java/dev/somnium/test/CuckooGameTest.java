package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import dev.somnium.entity.Cuckoo;
import dev.somnium.entity.CuckooBird;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.time.TimeZone;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public class CuckooGameTest {
    /** Uma casa no meio e um jogador a {@code distance} dela a partir do tick 10. */
    private static final class Scene {
        final GameTestHelper helper;
        final NightmareArena arena;
        final Cuckoo house;
        final double distance;
        ServerPlayer player;
        int tick;

        Scene(GameTestHelper helper, int slot, double distance) {
            this.helper = helper;
            arena = NightmareArena.open(helper, slot);
            house = arena.spawn(SomniumEntities.CUCKOO, 0, 1, 0);
            this.distance = distance;
        }

        List<CuckooBird> birds() { return arena.level().getEntitiesOfClass(CuckooBird.class, new AABB(arena.floor()).inflate(20)); }

        /**
         * O jogador entra no tick 10; dali em diante chama {@code each} a cada tick até ele dizer que acabou, confere e arruma.
         * Um ouvinte só: o jogo não garante a ordem de dois no mesmo tick, e {@code each} pularia ticks.
         */
        void until(BooleanSupplier each, Runnable check) {
            helper.onEachTick(() -> {
                if (++tick == 10) player = arena.player(helper, distance, 0);
                if (player == null || !each.getAsBoolean()) return;
                try {
                    check.run();
                } finally {
                    TestPlayers.leave(player);
                    arena.close();
                }
                helper.succeed();
            });
        }
    }

    @GameTest
    public void atributos(GameTestHelper helper) {
        var house = SomniumEntities.CUCKOO.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(house.getMaxHealth() == 20 && house.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6, "atributos");
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 262, SomniumEntities.CUCKOO, SomniumItems.SPECTRAL_GEAR, 100, (min, max) -> min == 0 && max >= 1 && max <= 4);
    }

    /** Fechada, a casa leva um quarto; aberta, tudo. No pássaro também, e a vida é a dela. */
    @GameTest(maxTicks = 200)
    public void dano(GameTestHelper helper) {
        var scene = new Scene(helper, 263, 11);
        float[] lost = new float[3];
        scene.until(() -> {
            if (scene.tick == 12) lost[0] = hit(scene, scene.house);
            if (!scene.house.isOut() || scene.birds().isEmpty()) return false;
            lost[1] = hit(scene, scene.house);
            lost[2] = hit(scene, scene.birds().getFirst());
            return true;
        }, () -> helper.assertTrue(lost[0] == 2.5F && lost[1] == 10 && lost[2] == 10, "fechada " + lost[0] + ", aberta " + lost[1] + ", pássaro " + lost[2]));
    }

    private static float hit(Scene scene, net.minecraft.world.entity.Entity target) {
        LivingEntity house = scene.house;
        house.setHealth(20);
        house.damageCooldownTime = 0;
        target.hurtServer(scene.arena.level(), scene.arena.level().damageSources().playerAttack(scene.player), 10);
        float lost = 20 - house.getHealth();
        house.setHealth(20);
        return lost;
    }

    @GameTest(maxTicks = 400)
    public void ritmo(GameTestHelper helper) { rhythm(helper, 264, 1, 100, 40); }

    @GameTest(maxTicks = 320)
    public void naAuraRapida(GameTestHelper helper) { rhythm(helper, 265, 1.3, 77, 31); }

    @GameTest(maxTicks = 560)
    public void naAuraLenta(GameTestHelper helper) { rhythm(helper, 266, 0.6, 167, 67); }

    private static void rhythm(GameTestHelper helper, int slot, double factor, int cycle, int out) {
        var scene = new Scene(helper, slot, 11.5);
        var zone = new TimeZone(3, factor, factor, entity -> entity == scene.house);
        var opened = new ArrayList<Integer>();
        var closed = new ArrayList<Integer>();
        int[] warned = {0};
        scene.until(() -> {
            if (factor != 1) TimeZones.apply(scene.arena.level(), scene.house.position(), zone);
            scene.player.setHealth(20);
            boolean isOut = scene.house.isOut();
            if (isOut && opened.size() == closed.size()) opened.add(scene.tick);
            if (!isOut && opened.size() > closed.size()) closed.add(scene.tick);
            if (opened.size() == 1 && scene.house.isWarning()) warned[0]++;
            return opened.size() == 2 && closed.size() == 2;
        }, () -> {
            int took = opened.get(1) - opened.get(0), stayed = closed.get(1) - opened.get(1);
            helper.assertTrue(Math.abs(took - cycle) <= 2 && Math.abs(stayed - out) <= 2, "ciclo de " + took + ", " + stayed + " fora");
            helper.assertTrue(Math.abs(warned[0] - 20 / factor) <= 2, warned[0] + " ticks de aviso");
        });
    }

    @GameTest(maxTicks = 200)
    public void aDoze(GameTestHelper helper) { leaps(helper, 267, 11.9, true); }

    @GameTest(maxTicks = 200)
    public void aTreze(GameTestHelper helper) { leaps(helper, 268, 13, false); }

    private static void leaps(GameTestHelper helper, int slot, double distance, boolean expected) {
        var scene = new Scene(helper, slot, distance);
        boolean[] seen = {false};
        scene.until(() -> {
            seen[0] |= scene.house.isOut() || scene.house.isWarning();
            return scene.tick == 150;
        }, () -> helper.assertTrue(seen[0] == expected, expected ? "não saltou" : "saltou"));
    }

    /** Um salto fere uma vez só, com 6, mesmo com o pássaro pairando em cima do jogador. */
    @GameTest(maxTicks = 250)
    public void acertaUmaVez(GameTestHelper helper) {
        var scene = new Scene(helper, 269, 5);
        float[] lost = {0};
        boolean[] out = {false};
        scene.until(() -> {
            lost[0] += 20 - scene.player.getHealth();
            scene.player.setHealth(20);
            scene.player.damageCooldownTime = 0;
            var pos = scene.arena.at(5, 1, 0);
            scene.player.snapTo(pos.x, pos.y, pos.z);
            boolean was = out[0];
            out[0] = scene.house.isOut();
            return was && !out[0];
        }, () -> helper.assertTrue(lost[0] == 6, "tirou " + lost[0]));
    }

    @GameTest(maxTicks = 250)
    public void vestirNoSalto(GameTestHelper helper) {
        var scene = new Scene(helper, 270, 10);
        boolean[] out = {false};
        float[] lost = {0};
        scene.until(() -> {
            lost[0] = Math.max(lost[0], 20 - scene.player.getHealth());
            boolean was = out[0];
            out[0] = scene.house.isOut();
            if (!was && out[0]) scene.player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(OreGear.UMBRITE.helmet));
            return was && !out[0];
        }, () -> helper.assertTrue(lost[0] == 0, "feriu quem vestiu a peça: " + lost[0]));
    }

    @GameTest(maxTicks = 250)
    public void naoSobraPassaro(GameTestHelper helper) {
        var scene = new Scene(helper, 271, 11);
        int[] gone = {0};
        scene.until(() -> {
            if (gone[0] == 0 && scene.house.isOut() && !scene.birds().isEmpty()) {
                scene.house.discard();
                gone[0] = scene.tick;
            }
            return gone[0] > 0 && scene.tick >= gone[0] + 2;
        }, () -> helper.assertTrue(scene.birds().isEmpty(), "o pássaro ficou"));
    }

    /** O prêmio sai uma vez só, na hora da morte: nem o pássaro nem o fim da casa dão outro. */
    @GameTest(maxTicks = 250)
    public void morrePeloPassaro(GameTestHelper helper) {
        var scene = new Scene(helper, 272, 11);
        int[] killed = {0}, atDeath = {0, 0}, later = {0, 0};
        scene.until(() -> {
            if (killed[0] == 0 && scene.house.isOut() && !scene.birds().isEmpty()) {
                scene.birds().getFirst().hurtServer(scene.arena.level(), scene.arena.level().damageSources().playerAttack(scene.player), 100);
                killed[0] = scene.tick;
                prize(scene, atDeath);
            }
            if (killed[0] == 0 || scene.tick < killed[0] + 24) return false;
            prize(scene, later);
            return true;
        }, () -> {
            String found = "XP e itens na morte " + java.util.Arrays.toString(atDeath) + ", depois " + java.util.Arrays.toString(later);
            helper.assertTrue(scene.house.isRemoved() && scene.birds().isEmpty(), "a casa ou o pássaro ficou");
            helper.assertTrue(atDeath[0] == 5 && atDeath[1] <= 1 && later[0] <= 5 && later[1] <= atDeath[1], found);
        });
    }

    private static void prize(Scene scene, int[] into) {
        var around = new AABB(scene.arena.floor()).inflate(16);
        into[0] = scene.arena.level().getEntitiesOfClass(ExperienceOrb.class, around).stream().mapToInt(ExperienceOrb::getValue).sum();
        into[1] = scene.arena.level().getEntitiesOfClass(ItemEntity.class, around).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** O corpo não gira atrás do olhar, e nada o empurra. */
    @GameTest(maxTicks = 60)
    public void naoSeMove(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 273);
        var house = arena.spawn(SomniumEntities.CUCKOO, 0, 1, 0);
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            house.setYHeadRot(60);
            arena.level().explode(null, house.getX() + 2, house.getY(), house.getZ(), 1, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        }).thenIdle(20).thenExecute(() -> {
            double moved = house.position().distanceTo(arena.at(0, 1, 0));
            float body = house.yBodyRot;
            arena.close();
            helper.assertTrue(moved < 0.01 && body == 0, "andou " + moved + ", corpo em " + body);
        }).thenSucceed();
    }
}
