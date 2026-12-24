package dev.somnium.test;

import java.util.List;
import java.util.stream.Stream;

import dev.somnium.entity.Truce;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.item.WakefulnessItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class TruceGameTest {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static void wear(ServerPlayer player, List<Item> pieces) {
        for (int i = 0; i < pieces.size(); i++) player.setItemSlot(SLOTS[i], new ItemStack(pieces.get(i)));
    }

    /** Correndo a 3 blocos com o que ele veste, acorda um Sonâmbulo? */
    private static void wakes(GameTestHelper helper, int slot, EquipmentSlot where, java.util.function.Supplier<Item> piece, boolean wakes) {
        var arena = NightmareArena.open(helper, slot);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        boolean[] woke = {false};
        helper.onEachTick(() -> {
            if (++tick[0] < 10) return;
            if (player[0] == null) {
                player[0] = arena.player(helper, 3, 0);
                player[0].setItemSlot(where, new ItemStack(piece.get()));
            }
            player[0].setPos(mob.position().add(3, 0, 0));
            SleepwalkerGameTest.sprint(player[0]);
            woke[0] |= mob.isAwake();
            if (tick[0] < 110) return;
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(woke[0] == wakes, piece.get() + (wakes ? " não devia acalmar" : " devia acalmar"));
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 150) public void umaPecaAcalma(GameTestHelper helper) { wakes(helper, 230, EquipmentSlot.FEET, () -> OreGear.LUNARITE.boots, false); }
    @GameTest(maxTicks = 150) public void outroMinerioNao(GameTestHelper helper) { wakes(helper, 231, EquipmentSlot.FEET, () -> OreGear.UMBRITE.boots, true); }
    @GameTest(maxTicks = 150) public void vigiliaNao(GameTestHelper helper) { wakes(helper, 232, EquipmentSlot.CHEST, () -> WakefulnessItems.CHESTPLATE, true); }

    @GameTest(maxTicks = 300)
    public void vestirNoMeio(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 233);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        float[] health = {0, 0, 0};
        helper.onEachTick(() -> {
            if (++tick[0] < 10) return;
            if (player[0] == null) player[0] = arena.player(helper, 1.5, 0);
            SleepwalkerGameTest.walk(player[0]);
            if (tick[0] == 50) {
                health[0] = player[0].getHealth();
                player[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(OreGear.LUNARITE.helmet));
                player[0].setHealth(20);
            }
            if (tick[0] == 130) {
                health[1] = player[0].getHealth();
                player[0].setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
            if (tick[0] < 200) return;
            health[2] = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health[0] < 20, "não atacou antes de vestir");
            helper.assertTrue(health[1] == 20, "atacou em trégua, vida " + health[1]);
            helper.assertTrue(health[2] < 20, "não voltou a atacar sem a peça");
            helper.succeed();
        });
    }

    /** O golpeado e quem está a 16 blocos atacam; quem está a 17, não. A trégua volta em 600 ticks. */
    @GameTest(maxTicks = 700)
    public void quebraEVolta(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 234);
        var struck = arena.spawn(SomniumEntities.SLEEPWALKER, -10, 1, 0);
        var near = arena.spawn(SomniumEntities.SLEEPWALKER, 5.9, 1, 0);
        var far = arena.spawn(SomniumEntities.SLEEPWALKER, 7, 1, 0);
        for (Mob mob : List.of(struck, near, far)) mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ServerPlayer[] players = {null, null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 10) {
                players[0] = arena.player(helper, -10, 3);
                players[1] = arena.player(helper, -10, 5);
                for (ServerPlayer player : players) wear(player, OreGear.LUNARITE.armor());
                helper.assertTrue(Truce.DREAM.calms(players[0]) && Truce.DREAM.calms(players[1]), "sem trégua no começo");
                players[0].attack(struck);
                helper.assertTrue(struck.isAwake() && near.isAwake(), "o golpeado ou o vizinho não reagiu");
                helper.assertFalse(far.isAwake(), "avisou quem está a 17 blocos");
                helper.assertFalse(Truce.DREAM.calms(players[0]), "a trégua não quebrou");
                helper.assertTrue(Truce.DREAM.calms(players[1]), "a quebra de um valeu para o outro");
                helper.assertFalse(struck.canAttack(players[1]), "o outro virou alvo");
            }
            if (tick[0] == 10 + Truce.BREAK_TICKS - 1) helper.assertFalse(Truce.DREAM.calms(players[0]), "voltou cedo");
            if (tick[0] < 10 + Truce.BREAK_TICKS + 1) return;
            boolean back = Truce.DREAM.calms(players[0]);
            for (ServerPlayer player : players) TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(back, "não voltou depois de 600 ticks");
            helper.succeed();
        });
    }

    /** Só o que o jogador faz quebra a trégua, e com o grupo todo daquele minério, não com o outro. */
    @GameTest(maxTicks = 60)
    public void oQueQuebra(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 235);
        helper.runAfterDelay(10, () -> {
            var level = arena.level();
            var player = arena.player(helper, 5, 0);
            wear(player, List.of(OreGear.LUNARITE.helmet, OreGear.UMBRITE.chestplate));
            var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
            mob.hurtServer(level, level.damageSources().onFire(), 1);
            mob.damageCooldownTime = 0;
            mob.hurtServer(level, level.damageSources().fall(), 1);
            mob.damageCooldownTime = 0;
            mob.hurtServer(level, level.damageSources().mobAttack(arena.spawn(EntityTypes.HUSK, -5, 1, 0)), 1);
            mob.damageCooldownTime = 0;
            boolean calm = Truce.DREAM.calms(player);
            var arrow = new Arrow(level, player, new ItemStack(Items.ARROW), null);
            mob.hurtServer(level, level.damageSources().arrow(arrow, player), 1);
            boolean dream = Truce.DREAM.calms(player), nightmare = Truce.NIGHTMARE.calms(player);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(calm, "fogo, queda ou outro mob quebrou a trégua");
            helper.assertFalse(dream, "a flecha não quebrou a trégua");
            helper.assertTrue(nightmare, "quebrou também com os do Pesadelo");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 150)
    public void pecaQuebra(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 236);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] < 10) return;
            if (player[0] == null) {
                player[0] = arena.player(helper, 1.5, 0);
                var boots = new ItemStack(OreGear.LUNARITE.boots);
                boots.setDamageValue(boots.getMaxDamage() - 1);
                player[0].setItemSlot(EquipmentSlot.FEET, boots);
            }
            SleepwalkerGameTest.walk(player[0]);
            if (tick[0] == 40) {
                helper.assertTrue(player[0].getHealth() == 20 && !mob.isAwake(), "a peça gasta não acalmou");
                player[0].getItemBySlot(EquipmentSlot.FEET).hurtAndBreak(1, player[0], EquipmentSlot.FEET);
            }
            if (tick[0] < 100) return;
            float health = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health < 20, "não atacou depois de a peça quebrar");
            helper.succeed();
        });
    }

    /** Os hostis de antes não ligam para a armadura. */
    @GameTest(maxTicks = 200)
    public void antigosIgnoram(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 237);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        float[] health = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 10) {
                player[0] = arena.player(helper, 0, 0);
                for (var type : List.of(SomniumEntities.CRAWLING_PHANTOM, SomniumEntities.ABYSSAL_PHANTOM, SomniumEntities.DISTORTED_VEX, SomniumEntities.PARALYSIS_SENTINEL, SomniumEntities.PENDULUM_SPECTER)) {
                    Mob mob = arena.spawn(type, 10, 1, 0);
                    for (Item piece : Stream.of(OreGear.LUNARITE, OreGear.UMBRITE).flatMap(gear -> gear.armor().stream()).toList()) {
                        for (EquipmentSlot slot : SLOTS) player[0].setItemSlot(slot, ItemStack.EMPTY);
                        player[0].setItemSlot(EquipmentSlot.CHEST, new ItemStack(piece));
                        helper.assertTrue(mob.canAttack(player[0]), type + " respeitou " + piece);
                    }
                    mob.discard();
                }
                wear(player[0], List.of(OreGear.LUNARITE.helmet, OreGear.UMBRITE.chestplate));
                arena.spawn(SomniumEntities.CRAWLING_PHANTOM, 2.5, 1, 0);
            }
            if (tick[0] == 80) {
                health[0] = player[0].getHealth();
                player[0].setHealth(20);
                // Pelas costas: o jogador olha para o sul.
                arena.spawn(SomniumEntities.PARALYSIS_SENTINEL, 0, 1, -4);
                arena.level().getEntitiesOfClass(dev.somnium.entity.CrawlingPhantom.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(30)).forEach(e -> e.discard());
            }
            if (tick[0] < 180) return;
            float after = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health[0] < 20, "o Phantom não atacou");
            helper.assertTrue(after < 20, "a Sentinela não atacou");
            helper.succeed();
        });
    }

    /** Olha para quem está em trégua. A conquista vem com 100 ticks a até 4 blocos, e não a 5. */
    @GameTest(maxTicks = 300)
    public void convivencia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 238);
        var mob = arena.spawn(SomniumEntities.SLEEPWALKER, 0, 1, 0);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ServerPlayer[] players = {null, null};
        int[] tick = {0}, got = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 10) {
                players[0] = arena.player(helper, 3.5, 0);
                players[1] = arena.player(helper, 5, 0);
                for (ServerPlayer player : players) wear(player, List.of(OreGear.LUNARITE.helmet));
            }
            if (tick[0] < 10) return;
            var advancement = arena.level().getServer().getAdvancements().get(dev.somnium.Somnium.id("truce"));
            if (got[0] == 0 && players[0].getAdvancements().getOrStartProgress(advancement).isDone()) got[0] = tick[0] - 10;
            if (tick[0] < 160) return;
            boolean second = players[1].getAdvancements().getOrStartProgress(advancement).isDone();
            Vec3 look = mob.getViewVector(1), way = players[0].getEyePosition().subtract(mob.getEyePosition()).normalize();
            for (ServerPlayer player : players) TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(got[0] >= 98 && got[0] <= 104, "conquista depois de " + got[0]);
            helper.assertFalse(second, "conquista a 5 blocos");
            helper.assertTrue(look.dot(way) > 0.95, "não olhava para o jogador: " + look.dot(way));
            helper.succeed();
        });
    }
}
