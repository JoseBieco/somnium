package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.somnium.Somnium;
import dev.somnium.item.OreGear;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** O equipamento de Lunarita é forte no Pesadelo; o de Umbrita, no Sonho. */
public class OreStrengthGameTest {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void near(GameTestHelper helper, String what, double got, double wanted) { helper.assertTrue(Math.abs(got - wanted) < 0.01, what + ": " + got + ", e não " + wanted); }

    private static float strike(NightmareArena arena, ServerPlayer player, Item weapon, EntityType<? extends Mob> victim) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        var mob = arena.spawn(victim, 1, 1, 0);
        float lost = WakefulnessGameTest.hit(player, mob);
        mob.discard();
        return lost;
    }

    /** Uma estocada de 5, como a da lança em carga. */
    static float stab(NightmareArena arena, ServerPlayer player, Item spear, EntityType<? extends Mob> victim) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(spear));
        for (int i = 0; i < 25; i++) player.doTick();
        var mob = arena.spawn(victim, 1, 1, 0);
        float before = mob.getHealth();
        player.stabAttack(EquipmentSlot.MAINHAND, mob, 5, true, false, false);
        float lost = before - mob.getHealth();
        mob.discard();
        return lost;
    }

    @GameTest
    public void armasNoBioma(GameTestHelper helper) {
        var got = new ArrayList<String>();
        var wanted = new ArrayList<String>();
        for (boolean nightmare : new boolean[] {false, true}) {
            var arena = NightmareArena.openIn(helper, 0, nightmare ? Somnium.NIGHTMARE : Somnium.DREAM);
            var player = arena.player(helper, 0, 0);
            for (OreGear gear : OreGear.ALL) {
                boolean strong = nightmare == (gear == OreGear.LUNARITE);
                String where = gear.name + (nightmare ? " no Pesadelo " : " no Sonho ");
                got.add(where + strike(arena, player, gear.sword, EntityTypes.PHANTOM) + " " + strike(arena, player, gear.sword, EntityTypes.PIG) + " " + strike(arena, player, gear.axe, EntityTypes.PHANTOM)
                    + " " + stab(arena, player, gear.spear, EntityTypes.PHANTOM) + " " + stab(arena, player, gear.spear, EntityTypes.PIG));
                wanted.add(where + (strong ? "8.5 6.5 11.0 7.0 5.0" : "6.5 6.5 9.0 5.0 5.0"));
            }
            TestPlayers.leave(player);
            arena.close();
        }
        helper.assertTrue(got.equals(wanted), "espada em Phantom e porco, machado em Phantom, lança em Phantom e porco: " + got);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void contraTecelao(GameTestHelper helper) {
        var arena = NightmareArena.openIn(helper, 1, Somnium.NIGHTMARE);
        var boss = WeaverGameTest.boss(arena, 350, 350);
        var player = arena.player(helper, 2, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 5) return;
            boss.open(1000, arena.at(0, 2.5, 0), false);
            float strong = WeaverGameTest.hit(player, boss, new ItemStack(OreGear.LUNARITE.sword)), weak = WeaverGameTest.hit(player, boss, new ItemStack(OreGear.UMBRITE.sword));
            wear(player, OreGear.LUNARITE.armor());
            float hurt = WakefulnessGameTest.loss(player, player.damageSources().indirectMagic(boss, boss), 10);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(strong == weak && weak > 5, "Lunarita " + strong + ", Umbrita " + weak);
            near(helper, "dano do Tecelão", hurt, 8.4);
            helper.succeed();
        });
    }

    private static void wear(ServerPlayer player, List<Item> pieces) { for (int i = 0; i < 4; i++) player.setItemSlot(ARMOR[i], new ItemStack(i < pieces.size() ? pieces.get(i) : Items.AIR)); }

    /** Dano mágico, que a defesa da armadura não muda. */
    private static float magic(NightmareArena arena, ServerPlayer player, EntityType<? extends Mob> attacker) {
        var mob = arena.spawn(attacker, 5, 3, 0);
        float lost = WakefulnessGameTest.loss(player, player.damageSources().indirectMagic(mob, mob), 10);
        mob.discard();
        return lost;
    }

    @GameTest
    public void armadura(GameTestHelper helper) {
        for (boolean nightmare : new boolean[] {false, true}) {
            var arena = NightmareArena.openIn(helper, 2, nightmare ? Somnium.NIGHTMARE : Somnium.DREAM);
            var player = arena.player(helper, 0, 0);
            OreGear strong = nightmare ? OreGear.LUNARITE : OreGear.UMBRITE, weak = nightmare ? OreGear.UMBRITE : OreGear.LUNARITE;
            wear(player, strong.armor().subList(0, 1));
            float one = magic(arena, player, SomniumEntities.ABYSSAL_PHANTOM);
            wear(player, strong.armor());
            float all = magic(arena, player, SomniumEntities.ABYSSAL_PHANTOM), husk = magic(arena, player, EntityTypes.HUSK);
            wear(player, weak.armor());
            float own = magic(arena, player, SomniumEntities.ABYSSAL_PHANTOM);
            // Cada peça vale pelo que é, e as reduções se combinam.
            wear(player, List.of(strong.helmet, WakefulnessItems.CHESTPLATE, strong.leggings, weak.boots));
            float mixed = magic(arena, player, SomniumEntities.ABYSSAL_PHANTOM);
            TestPlayers.leave(player);
            arena.close();
            String where = nightmare ? "Pesadelo, " : "Sonho, ";
            near(helper, where + "uma peça", one, 9.6);
            near(helper, where + "quatro peças", all, 8.4);
            near(helper, where + "de um Husk", husk, 10);
            near(helper, where + "no bioma do próprio minério", own, 10);
            near(helper, where + "misturada", mixed, 7.36);
        }
        helper.succeed();
    }

    private static double digging(ServerPlayer player, Item held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
        player.doTick();
        return player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
    }

    @GameTest
    public void mineraMais(GameTestHelper helper) {
        float[] progress = new float[2];
        for (boolean nightmare : new boolean[] {false, true}) {
            var arena = NightmareArena.openIn(helper, 3, nightmare ? Somnium.NIGHTMARE : Somnium.DREAM);
            var player = arena.player(helper, 0, 0);
            var got = new ArrayList<Double>();
            for (OreGear gear : OreGear.ALL) for (Item tool : gear.tools()) got.add(digging(player, tool));
            digging(player, OreGear.LUNARITE.pickaxe);
            player.setOnGround(true);
            var stone = arena.floor().offset(2, 1, 0);
            arena.level().setBlock(stone, SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
            progress[nightmare ? 1 : 0] = arena.level().getBlockState(stone).getDestroyProgress(player, arena.level(), stone);
            arena.level().removeBlock(stone, false);
            TestPlayers.leave(player);
            arena.close();
            // espada, picareta, machado, pá, enxada, lança
            var strong = List.of(1.0, 1.25, 1.25, 1.25, 1.25, 1.0);
            var plain = List.of(1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
            helper.assertTrue(got.subList(0, 6).equals(nightmare ? strong : plain) && got.subList(6, 12).equals(nightmare ? plain : strong), (nightmare ? "Pesadelo " : "Sonho ") + got);
        }
        helper.assertTrue(Math.abs(progress[1] / progress[0] - 1.25) < 1e-3, "Pedra de Insônia: " + progress[0] + " no Sonho, " + progress[1] + " no Pesadelo");
        helper.succeed();
    }

    private static void go(ServerPlayer player, NightmareArena arena) {
        Vec3 to = arena.at(0, 1, 0);
        player.teleportTo(arena.level(), to.x, to.y, to.z, Set.of(), 0, 0, true);
    }

    /** Em quantos ticks a velocidade chega ao valor. */
    private static int until(ServerPlayer player, double speed) {
        for (int i = 1; i <= 21; i++) {
            player.doTick();
            if (player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) == speed) return i;
        }
        return 99;
    }

    @GameTest
    public void atravessaFronteira(GameTestHelper helper) {
        var dream = NightmareArena.openIn(helper, 4, Somnium.DREAM);
        var nightmare = NightmareArena.openIn(helper, 4, Somnium.NIGHTMARE);
        var player = nightmare.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OreGear.LUNARITE.pickaxe));
        int on = until(player, 1.25);
        go(player, dream);
        int off = until(player, 1);
        go(player, nightmare);
        int again = until(player, 1.25);
        TestPlayers.leave(player);
        dream.close();
        nightmare.close();
        helper.assertTrue(on <= 20 && off <= 20 && again <= 20, "ligou em " + on + ", desligou em " + off + ", ligou de novo em " + again);
        helper.succeed();
    }

    @GameTest
    public void naoFicaPreso(GameTestHelper helper) {
        var arena = NightmareArena.openIn(helper, 5, Somnium.NIGHTMARE);
        var id = UUID.randomUUID();
        var player = arena.player(helper, 0, 0);
        double on = digging(player, OreGear.LUNARITE.pickaxe), swapped = digging(player, OreGear.LUNARITE.sword), other = digging(player, Items.IRON_PICKAXE), bare = digging(player, Items.AIR);
        digging(player, OreGear.LUNARITE.pickaxe);
        player.hurtServer(arena.level(), player.damageSources().genericKill(), 1000);
        var reborn = player.level().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        double afterDeath = reborn.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        TestPlayers.leave(reborn);

        var leaver = TestPlayers.join(helper, new Vec3(1, 2, 1), id);
        go(leaver, arena);
        double before = digging(leaver, OreGear.LUNARITE.pickaxe);
        TestPlayers.leave(leaver);
        var back = TestPlayers.join(helper, new Vec3(1, 2, 1), id);
        double saved = back.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        TestPlayers.leave(back);
        arena.close();
        helper.assertTrue(on == 1.25 && before == 1.25, "não ligou: " + on + ", " + before);
        helper.assertTrue(swapped == 1 && other == 1 && bare == 1 && afterDeath == 1 && saved == 1, "espada " + swapped + ", picareta de Ferro " + other + ", mão vazia " + bare + ", depois de morrer " + afterDeath + ", depois de sair " + saved);
        helper.succeed();
    }

    @GameTest
    public void foraDoPlano(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        player.getFoodData().setFoodLevel(10);
        for (OreGear gear : OreGear.ALL) {
            double speed = digging(player, gear.pickaxe);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(gear.sword));
            var phantom = helper.spawn(EntityTypes.PHANTOM, 1, 3, 1);
            float hit = WakefulnessGameTest.hit(player, phantom);
            wear(player, gear.armor());
            float hurt = WakefulnessGameTest.loss(player, player.damageSources().indirectMagic(phantom, phantom), 10);
            phantom.discard();
            helper.assertTrue(speed == 1 && hit == 6.5F && hurt == 10, gear.name + " na Superfície: velocidade " + speed + ", golpe " + hit + ", dano " + hurt);
        }
        TestPlayers.leave(player);
        helper.succeed();
    }
}
