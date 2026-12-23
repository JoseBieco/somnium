package dev.somnium.item;

import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

/** O que sai de um dos dois minérios do Plano: Lunarita, do Sonho, e Umbrita, do Pesadelo. */
public final class OreGear {
    public static final OreGear LUNARITE = new OreGear("lunarite"), UMBRITE = new OreGear("umbrite");
    public static final List<OreGear> ALL = List.of(LUNARITE, UMBRITE);

    public final String name;
    public Item raw, ingot, sword, pickaxe, axe, shovel, hoe, spear, helmet, chestplate, leggings, boots;

    private OreGear(String name) { this.name = name; }

    public Block ore() { return this == LUNARITE ? SomniumBlocks.LUNARITE_ORE : SomniumBlocks.UMBRITE_ORE; }

    public static void register(Registrar registrar) { ALL.forEach(gear -> gear.registerItems(registrar)); }

    private void registerItems(Registrar registrar) {
        raw = SomniumItems.item(registrar, "raw_" + name, Item::new, new Item.Properties());
        ingot = SomniumItems.item(registrar, name + "_ingot", Item::new, new Item.Properties());

        // Entre o Ferro e o Diamante.
        TagKey<Item> repairs = TagKey.create(Registries.ITEM, Somnium.id("repairs_" + name));
        var tool = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 750, 7, 2.5F, 14, repairs);
        var armor = new ArmorMaterial(24, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 5, ArmorType.CHESTPLATE, 7, ArmorType.HELMET, 3), 12, SoundEvents.ARMOR_EQUIP_IRON, 1, 0, repairs, ResourceKey.create(EquipmentAssets.ROOT_ID, Somnium.id(name)));
        sword = item(registrar, "sword", new Item.Properties().sword(tool, 3, -2.4F));
        pickaxe = item(registrar, "pickaxe", new Item.Properties().pickaxe(tool, 1, -2.8F));
        axe = item(registrar, "axe", new Item.Properties().axe(tool, 5.5F, -3));
        shovel = item(registrar, "shovel", new Item.Properties().shovel(tool, 1.5F, -3));
        hoe = item(registrar, "hoe", new Item.Properties().hoe(tool, -2.5F, -0.5F));
        spear = item(registrar, "spear", new Item.Properties().spear(tool, 1, 1.0125F, 0.55F, 2.75F, 10.5F, 6.625F, 5.1F, 10.625F, 4.6F));
        helmet = item(registrar, "helmet", new Item.Properties().humanoidArmor(armor, ArmorType.HELMET));
        chestplate = item(registrar, "chestplate", new Item.Properties().humanoidArmor(armor, ArmorType.CHESTPLATE));
        leggings = item(registrar, "leggings", new Item.Properties().humanoidArmor(armor, ArmorType.LEGGINGS));
        boots = item(registrar, "boots", new Item.Properties().humanoidArmor(armor, ArmorType.BOOTS));
    }

    private Item item(Registrar registrar, String piece, Item.Properties properties) { return SomniumItems.item(registrar, name + "_" + piece, Item::new, properties); }

    public List<Item> tools() { return List.of(sword, pickaxe, axe, shovel, hoe, spear); }

    public List<Item> armor() { return List.of(helmet, chestplate, leggings, boots); }

    /** Quantas das quatro peças de armadura ele veste. */
    public int pieces(LivingEntity entity) {
        int worn = 0;
        for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) if (armor().contains(entity.getItemBySlot(slot).getItem())) worn++;
        return worn;
    }
}
