package dev.somnium.item;

import java.util.List;

import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** O que sai de um dos dois minérios do Plano: Lunarita, do Sonho, e Umbrita, do Pesadelo. */
public final class OreGear {
    public static final OreGear LUNARITE = new OreGear("lunarite"), UMBRITE = new OreGear("umbrite");
    public static final List<OreGear> ALL = List.of(LUNARITE, UMBRITE);

    public final String name;
    public Item raw, ingot;

    private OreGear(String name) { this.name = name; }

    public Block ore() { return this == LUNARITE ? SomniumBlocks.LUNARITE_ORE : SomniumBlocks.UMBRITE_ORE; }

    public static void register(Registrar registrar) { ALL.forEach(gear -> gear.registerItems(registrar)); }

    private void registerItems(Registrar registrar) {
        raw = SomniumItems.item(registrar, "raw_" + name, Item::new, new Item.Properties());
        ingot = SomniumItems.item(registrar, name + "_ingot", Item::new, new Item.Properties());
    }
}
