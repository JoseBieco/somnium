package dev.somnium.test;

import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;

public class HandBellGameTest {
    @GameTest(maxTicks = 200, skyAccess = true)
    public void sinoDeMao(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
        ItemStack bell = new ItemStack(SomniumItems.SPECTRAL_HAND_BELL);
        player.setItemInHand(InteractionHand.MAIN_HAND, bell);
        var allay = helper.spawnWithNoFreeWill(SomniumEntities.CLOUD_ALLAY, new BlockPos(3, 4, 3));
        allay.snapTo(player.position().add(0, 16, 0));
        player.gameMode.useItem(player, level, bell, InteractionHand.MAIN_HAND);
        var drafts = level.getEntitiesOfClass(Updraft.class, allay.getBoundingBox().inflate(3, 20, 3));
        drafts.forEach(Updraft::discard);
        helper.assertTrue(drafts.size() == 1, "correntes: " + drafts.size());
        helper.assertTrue(player.getCooldowns().isOnCooldown(bell), "sem recarga");
        // A recarga do jogador conta quando o jogador recebe tick, o que a conexão falsa não garante: contamos aqui.
        for (int i = 0; i < 119; i++) player.getCooldowns().tick();
        helper.assertTrue(player.getCooldowns().isOnCooldown(bell), "recarga menor que 120");
        player.getCooldowns().tick();
        helper.assertFalse(player.getCooldowns().isOnCooldown(bell), "recarga maior que 120");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void receitas(GameTestHelper helper) {
        craft(helper, SomniumBlocks.DREAM_CATCHER.asItem(), "TTTWWWSPS");
        craft(helper, SomniumItems.SPECTRAL_HAND_BELL, "ABA.T....");
        helper.succeed();
    }

    private static void craft(GameTestHelper helper, Item expected, String grid) {
        var items = grid.chars().mapToObj(c -> switch (c) {
            case 'T' -> new ItemStack(SomniumBlocks.DREAM_PLANKS);
            case 'W' -> new ItemStack(Items.COBWEB);
            case 'S' -> new ItemStack(Items.STRING);
            case 'P' -> new ItemStack(Items.PHANTOM_MEMBRANE);
            case 'A' -> new ItemStack(Items.AMETHYST_SHARD);
            case 'B' -> new ItemStack(Items.BELL);
            default -> ItemStack.EMPTY;
        }).toList();
        var input = CraftingInput.of(3, 3, items);
        var level = helper.getLevel();
        ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(expected) && made.getCount() == 1, "a receita deu " + made);
    }
}
