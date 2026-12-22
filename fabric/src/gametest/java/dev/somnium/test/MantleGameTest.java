package dev.somnium.test;

import java.util.List;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;

public class MantleGameTest {
    private static final Input JUMP = new Input(false, false, false, false, true, false, false);

    @GameTest
    public void quedaPlanando(GameTestHelper helper) {
        for (boolean mantle : new boolean[] {true, false}) {
            var player = TestPlayers.join(helper, new Vec3(2, 6, 2));
            if (mantle) player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SomniumItems.CLOUD_MANTLE));
            player.setNoGravity(true);
            player.setLastClientInput(JUMP);
            for (int jump = 0; jump < 2; jump++) {
                player.setOnGround(true);
                player.fallDistance = 0;
                player.doTick();
                player.setOnGround(false);
                for (int i = 1; i <= 61; i++) {
                    player.fallDistance += 0.1;
                    player.doTick();
                    helper.assertTrue(player.fallDistance > 0 == (!mantle || i > 60), (mantle ? "com" : "sem") + " Manto, tick " + i + ": queda " + player.fallDistance);
                }
            }
            player.setOnGround(true);
            player.doTick();
            player.setOnGround(false);
            player.setLastClientInput(Input.EMPTY);
            player.fallDistance = 1;
            player.doTick();
            helper.assertTrue(player.fallDistance > 0, "planou sem segurar o pulo");
            TestPlayers.leave(player);
        }
        helper.succeed();
    }

    @GameTest
    public void item(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        var stack = new ItemStack(SomniumItems.CLOUD_MANTLE);
        player.setItemSlot(EquipmentSlot.CHEST, stack);
        player.doTick();
        double armor = player.getAttributeValue(Attributes.ARMOR);
        TestPlayers.leave(player);
        helper.assertTrue(armor == 3 && stack.getMaxDamage() == 240 && stack.isValidRepairItem(new ItemStack(SomniumItems.STELLAR_MEMBRANE)), "defesa " + armor + ", durabilidade " + stack.getMaxDamage());
        Item m = SomniumItems.STELLAR_MEMBRANE, wool = SomniumBlocks.DREAM_WOOL.asItem();
        var input = CraftingInput.of(3, 3, List.of(m, SomniumItems.WAKEFULNESS_CRYSTAL, m, wool, m, wool, wool, Items.AIR, wool).stream().map(ItemStack::new).toList());
        var recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input).is(SomniumItems.CLOUD_MANTLE), "receita");
        helper.succeed();
    }
}
