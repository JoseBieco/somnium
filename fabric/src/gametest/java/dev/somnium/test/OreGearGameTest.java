package dev.somnium.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import net.minecraft.world.level.block.Blocks;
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

    private static double of(Item item, Holder<Attribute> attribute, double base, EquipmentSlot slot) { return new ItemStack(item).get(DataComponents.ATTRIBUTE_MODIFIERS).compute(attribute, base, slot); }

    @GameTest
    public void numeros(GameTestHelper helper) {
        for (OreGear gear : OreGear.ALL) {
            var hits = gear.tools().stream().map(tool -> of(tool, Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND)).toList();
            helper.assertTrue(hits.equals(List.of(6.5, 4.5, 9.0, 5.0, 1.0, 3.5)), gear.name + ", espada, picareta, machado, pá, enxada, lança: " + hits);
            for (Item tool : gear.tools()) helper.assertTrue(new ItemStack(tool).getMaxDamage() == 750, tool + " dura " + new ItemStack(tool).getMaxDamage());
            var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
            var worn = new ArrayList<String>();
            for (int i = 0; i < 4; i++) worn.add(of(gear.armor().get(i), Attributes.ARMOR, 0, slots.get(i)) + "/" + of(gear.armor().get(i), Attributes.ARMOR_TOUGHNESS, 0, slots.get(i)) + "/" + new ItemStack(gear.armor().get(i)).getMaxDamage());
            helper.assertTrue(worn.equals(List.of("3.0/1.0/264", "7.0/1.0/384", "5.0/1.0/360", "2.0/1.0/312")), gear.name + ", defesa/resistência/durabilidade: " + worn);
        }
        helper.succeed();
    }

    @GameTest
    public void mineraComoFerro(GameTestHelper helper) {
        for (OreGear gear : OreGear.ALL) {
            var pickaxe = new ItemStack(gear.pickaxe);
            helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) && !pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()) && !pickaxe.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()), gear.name + " minera o que não devia, ou o contrário");
            helper.assertTrue(pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 7, "velocidade " + pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState()));
        }
        helper.succeed();
    }

    @GameTest
    public void encantaEConserta(GameTestHelper helper) {
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (OreGear gear : OreGear.ALL) {
            var other = gear == OreGear.LUNARITE ? OreGear.UMBRITE : OreGear.LUNARITE;
            var suits = Map.of(gear.sword, Enchantments.SHARPNESS, gear.pickaxe, Enchantments.EFFICIENCY, gear.axe, Enchantments.EFFICIENCY, gear.shovel, Enchantments.EFFICIENCY, gear.hoe, Enchantments.EFFICIENCY,
                gear.spear, Enchantments.LUNGE, gear.helmet, Enchantments.PROTECTION, gear.chestplate, Enchantments.PROTECTION, gear.leggings, Enchantments.PROTECTION, gear.boots, Enchantments.PROTECTION);
            suits.forEach((item, enchantment) -> {
                var stack = new ItemStack(item);
                int value = stack.get(DataComponents.ENCHANTABLE).value();
                helper.assertTrue(value == (gear.armor().contains(item) ? 12 : 14) && enchantments.getOrThrow(enchantment).value().canEnchant(stack), item + ": " + value + ", recusa " + enchantment);
                helper.assertTrue(stack.isValidRepairItem(new ItemStack(gear.ingot)) && !stack.isValidRepairItem(new ItemStack(other.ingot)) && !stack.isValidRepairItem(new ItemStack(Items.DIAMOND)), item + " aceita o reparo errado");
            });
        }
        helper.succeed();
    }

    @GameTest
    public void receitas(GameTestHelper helper) {
        for (OreGear gear : OreGear.ALL) {
            var shapes = new LinkedHashMap<Item, String>();
            shapes.put(gear.helmet, "XXX/X X");
            shapes.put(gear.chestplate, "X X/XXX/XXX");
            shapes.put(gear.leggings, "XXX/X X/X X");
            shapes.put(gear.boots, "X X/X X");
            shapes.put(gear.sword, "X/X/#");
            shapes.put(gear.pickaxe, "XXX/ # / # ");
            shapes.put(gear.axe, "XX/X#/ #");
            shapes.put(gear.shovel, "X/#/#");
            shapes.put(gear.hoe, "XX/ #/ #");
            shapes.put(gear.spear, "  X/ # /#  ");
            shapes.forEach((item, shape) -> {
                var rows = shape.split("/");
                var grid = shape.replace("/", "").chars().mapToObj(c -> c == 'X' ? new ItemStack(gear.ingot) : c == '#' ? new ItemStack(Items.STICK) : ItemStack.EMPTY).toList();
                WoodGameTest.craft(helper, rows[0].length(), rows.length, grid, item, 1);
            });
        }
        helper.succeed();
    }
}
