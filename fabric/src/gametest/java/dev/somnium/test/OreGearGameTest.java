package dev.somnium.test;

import java.util.Collections;
import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class OreGearGameTest {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> enchantment, int level) {
        var stack = new ItemStack(item);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
        return stack;
    }

    /** Quantos {@code drop} saem de um bloco quebrado. */
    private static int mined(GameTestHelper helper, ServerPlayer player, Block block, ItemStack tool, Item drop) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(4)).forEach(item -> item.discard());
        helper.setBlock(POS, block);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        player.gameMode.destroyBlock(helper.absolutePos(POS));
        return WoodGameTest.dropped(helper, POS, drop);
    }

    @GameTest
    public void mineracao(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        var lunarite = SomniumBlocks.LUNARITE_ORE;
        var umbrite = SomniumBlocks.UMBRITE_ORE;
        Item rawLunarite = OreGear.LUNARITE.raw, rawUmbrite = OreGear.UMBRITE.raw;
        var got = List.of(mined(helper, player, lunarite, new ItemStack(Items.WOODEN_PICKAXE), rawLunarite), mined(helper, player, lunarite, new ItemStack(Items.STONE_PICKAXE), rawLunarite),
            mined(helper, player, umbrite, new ItemStack(Items.STONE_PICKAXE), rawUmbrite), mined(helper, player, umbrite, new ItemStack(Items.IRON_PICKAXE), rawUmbrite),
            mined(helper, player, lunarite, enchanted(helper, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1), lunarite.asItem()), mined(helper, player, umbrite, enchanted(helper, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1), umbrite.asItem()));
        int lucky = 0;
        for (int i = 0; i < 200; i++) lucky += mined(helper, player, i % 2 == 0 ? lunarite : umbrite, enchanted(helper, Items.NETHERITE_PICKAXE, Enchantments.FORTUNE, 3), i % 2 == 0 ? rawLunarite : rawUmbrite);
        TestPlayers.leave(player);
        helper.assertTrue(got.equals(List.of(0, 1, 0, 1, 1, 1)), "madeira e pedra na Lunarita, pedra e ferro na Umbrita, Toque Suave nas duas: " + got);
        helper.assertTrue(lucky >= 360 && lucky <= 520, "Fortuna III em 200: " + lucky);
        helper.succeed();
    }

    @GameTest
    public void fundicao(GameTestHelper helper) {
        for (OreGear gear : OreGear.ALL) for (Item source : new Item[] {gear.raw, gear.ore().asItem()}) {
            smelts(helper, RecipeType.SMELTING, source, gear.ingot);
            smelts(helper, RecipeType.BLASTING, source, gear.ingot);
        }
        helper.succeed();
    }

    private static <T extends AbstractCookingRecipe> void smelts(GameTestHelper helper, RecipeType<T> type, Item source, Item ingot) {
        var level = helper.getLevel();
        var recipe = level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(new ItemStack(source)), level);
        var iron = level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Items.RAW_IRON)), level).orElseThrow().value();
        helper.assertTrue(recipe.isPresent(), type + " não aceita " + source);
        var made = recipe.get().value().assemble(new SingleRecipeInput(new ItemStack(source)));
        helper.assertTrue(made.is(ingot) && made.getCount() == 1 && recipe.get().value().cookingTime() == iron.cookingTime() && recipe.get().value().experience() == 0.7F, source + " em " + type + ": " + made);
    }

    @GameTest
    public void blocosDeMetal(GameTestHelper helper) {
        for (OreGear gear : OreGear.ALL) {
            var ids = helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM);
            Item metal = ids.getValue(Somnium.id(gear.name + "_block")), raw = ids.getValue(Somnium.id("raw_" + gear.name + "_block"));
            WoodGameTest.craft(helper, 3, 3, Collections.nCopies(9, new ItemStack(gear.ingot)), metal, 1);
            WoodGameTest.craft(helper, 1, 1, List.of(new ItemStack(metal)), gear.ingot, 9);
            WoodGameTest.craft(helper, 3, 3, Collections.nCopies(9, new ItemStack(gear.raw)), raw, 1);
            WoodGameTest.craft(helper, 1, 1, List.of(new ItemStack(raw)), gear.raw, 9);
        }
        helper.succeed();
    }
}
