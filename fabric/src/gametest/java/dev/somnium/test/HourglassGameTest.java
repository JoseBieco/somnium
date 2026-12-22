package dev.somnium.test;

import java.util.List;

import dev.somnium.registry.SomniumItems;
import dev.somnium.time.TimeZones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;

public class HourglassGameTest {
    @GameTest(maxTicks = 140)
    public void bolha(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 57);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_HOURGLASS));
        var husk = arena.spawn(EntityTypes.HUSK, 4, 1, 0);
        var wither = arena.spawn(EntityTypes.WITHER, -3, 1, 0);
        husk.setNoAi(true);
        wither.setNoAi(true);
        Arrow[] arrow = {null};
        Vec3[] spot = {null};
        int[] tick = {-10};
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 0) return;
            if (now == 0) {
                player.getMainHandItem().use(arena.level(), player, InteractionHand.MAIN_HAND);
                arrow[0] = new Arrow(EntityTypes.ARROW, arena.level());
                arrow[0].setPos(arena.at(0, 4, 2));
                arrow[0].setDeltaMovement(0.3, 0.1, 0);
                arena.level().addFreshEntity(arrow[0]);
                return;
            }
            if (now == 2) spot[0] = arrow[0].position();
            boolean active = now <= 80;
            helper.assertTrue(TimeZones.factorOf(husk) == (active ? 0.2 : 1), "zumbi no tick " + now + ": " + TimeZones.factorOf(husk));
            helper.assertTrue(TimeZones.factorOf(player) == 1 && TimeZones.factorOf(wither) == 1, "jogador e Wither não podem ser afetados");
            if (now == 80) helper.assertTrue(arrow[0].position().distanceTo(spot[0]) < 0.2, "a flecha andou " + arrow[0].position().distanceTo(spot[0]));
            if (now < 90) return;
            double moved = arrow[0].position().distanceTo(spot[0]);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(moved > 1, "a flecha não retomou o voo: " + moved);
            helper.succeed();
        });
    }

    @GameTest
    public void oitoUsos(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var level = helper.getLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_HOURGLASS));
        for (int used = 1; used <= 8; used++) {
            var stack = player.getMainHandItem();
            helper.assertTrue(stack.isBarVisible() == used > 1, "barra antes do uso " + used);
            player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().isEmpty() == (used == 8), "depois do uso " + used + ": " + player.getMainHandItem());
            var hourglass = new ItemStack(SomniumItems.DREAM_HOURGLASS);
            helper.assertTrue(player.getCooldowns().isOnCooldown(hourglass), "sem recarga");
            if (used == 1) {
                player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
                helper.assertTrue(player.getMainHandItem().get(SomniumItems.HOURGLASS_USES) == 7, "usou durante a recarga");
                for (int i = 0; i < 899; i++) player.getCooldowns().tick();
                helper.assertTrue(player.getCooldowns().isOnCooldown(hourglass), "recarga menor que 900");
                player.getCooldowns().tick();
                helper.assertFalse(player.getCooldowns().isOnCooldown(hourglass), "recarga maior que 900");
            } else player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(hourglass));
        }

        var worn = new ItemStack(SomniumItems.DREAM_HOURGLASS);
        worn.set(SomniumItems.HOURGLASS_USES, 3);
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 1, List.of(worn.copy(), worn.copy())), level).isEmpty(), "a bancada junta duas gastas");
        var access = ContainerLevelAccess.create(level, player.blockPosition());
        for (var menu : List.of(new GrindstoneMenu(0, player.getInventory(), access), new AnvilMenu(0, player.getInventory(), access))) {
            menu.getSlot(0).set(worn.copy());
            menu.getSlot(1).set(worn.copy());
            helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), menu + " junta duas gastas");
        }
        TestPlayers.leave(player);
        helper.succeed();
    }
}
