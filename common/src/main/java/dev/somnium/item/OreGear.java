package dev.somnium.item;

import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** O que sai de um dos dois minérios do Plano: Lunarita, do Sonho, e Umbrita, do Pesadelo. */
public final class OreGear {
    public static final OreGear LUNARITE = new OreGear("lunarite"), UMBRITE = new OreGear("umbrite");
    public static final List<OreGear> ALL = List.of(LUNARITE, UMBRITE);

    private static final float ONEIRIC_BONUS = 2, PIECE_PROTECTION = 0.04F;
    private static final AttributeModifier MINING_BONUS = new AttributeModifier(Somnium.id("ore_gear_mining"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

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
        sword = SomniumItems.item(registrar, name + "_sword", Weapon::new, described("sword", 1).sword(tool, 3, -2.4F));
        pickaxe = SomniumItems.item(registrar, name + "_pickaxe", Item::new, described("pickaxe", 1).pickaxe(tool, 1, -2.8F));
        axe = SomniumItems.item(registrar, name + "_axe", Weapon::new, described("axe", 2).axe(tool, 5.5F, -3));
        shovel = SomniumItems.item(registrar, name + "_shovel", Item::new, described("shovel", 1).shovel(tool, 1.5F, -3));
        hoe = SomniumItems.item(registrar, name + "_hoe", Item::new, described("hoe", 1).hoe(tool, -2.5F, -0.5F));
        spear = SomniumItems.item(registrar, name + "_spear", Weapon::new, described("spear", 1).spear(tool, 1, 1.0125F, 0.55F, 2.75F, 10.5F, 6.625F, 5.1F, 10.625F, 4.6F));
        helmet = SomniumItems.item(registrar, name + "_helmet", Item::new, described("helmet", 2).humanoidArmor(armor, ArmorType.HELMET));
        chestplate = SomniumItems.item(registrar, name + "_chestplate", Item::new, described("chestplate", 2).humanoidArmor(armor, ArmorType.CHESTPLATE));
        leggings = SomniumItems.item(registrar, name + "_leggings", Item::new, described("leggings", 2).humanoidArmor(armor, ArmorType.LEGGINGS));
        boots = SomniumItems.item(registrar, name + "_boots", Item::new, described("boots", 2).humanoidArmor(armor, ArmorType.BOOTS));
    }

    private Item.Properties described(String piece, int lines) { return SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane." + name + "_" + piece, lines); }

    public List<Item> tools() { return List.of(sword, pickaxe, axe, shovel, hoe, spear); }

    public List<Item> armor() { return List.of(helmet, chestplate, leggings, boots); }

    /** Quantas das quatro peças de armadura ele veste. */
    public int pieces(LivingEntity entity) {
        int worn = 0;
        for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) if (armor().contains(entity.getItemBySlot(slot).getItem())) worn++;
        return worn;
    }

    /** Cada um é forte no bioma do outro. */
    public boolean isStrongAt(Level level, BlockPos pos) { return level.getBiome(pos).is(this == LUNARITE ? Somnium.NIGHTMARE : Somnium.DREAM); }

    /** O dano que chega à armadura de quem veste as peças no bioma em que são fortes. */
    public static float protect(LivingEntity entity, DamageSource source, float damage) {
        if (source.getEntity() == null || !source.getEntity().is(WakefulnessItems.ONEIRIC)) return damage;
        for (OreGear gear : ALL) {
            int pieces = gear.pieces(entity);
            if (pieces > 0 && gear.isStrongAt(entity.level(), entity.blockPosition())) damage *= 1 - PIECE_PROTECTION * pieces;
        }
        return damage;
    }

    private boolean digsFaster(ServerPlayer player) {
        Item held = player.getMainHandItem().getItem();
        return (held == pickaxe || held == axe || held == shovel || held == hoe) && isStrongAt(player.level(), player.blockPosition());
    }

    public static void tick(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        boolean bonus = LUNARITE.digsFaster(player) || UMBRITE.digsFaster(player);
        if (bonus == speed.hasModifier(MINING_BONUS.id())) return;
        if (bonus) speed.addTransientModifier(MINING_BONUS);
        else speed.removeModifier(MINING_BONUS);
    }

    private class Weapon extends Item {
        Weapon(Properties properties) { super(properties); }

        @Override
        public float getAttackDamageBonus(Entity victim, float damage, DamageSource source) {
            Entity attacker = source.getEntity();
            return attacker != null && WakefulnessItems.takesFlatBonus(victim) && isStrongAt(attacker.level(), attacker.blockPosition()) ? ONEIRIC_BONUS : 0;
        }
    }
}
