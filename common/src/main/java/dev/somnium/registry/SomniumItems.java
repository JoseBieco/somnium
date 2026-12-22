package dev.somnium.registry;

import java.util.function.Function;

import dev.somnium.Somnium;
import dev.somnium.item.SpectralHandBellItem;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SomniumItems {
    private static final float HAND_BELL_COOLDOWN_SECONDS = 6; // 120 ticks

    public static Item SPECTRAL_HAND_BELL;
    public static Item WAKEFULNESS_CRYSTAL;
    public static Item STELLAR_MEMBRANE;
    public static Item SPECTRAL_GEAR;
    public static Item WAKEFULNESS_ESSENCE;
    public static SoundEvent HAND_BELL_RING;

    private SomniumItems() {}

    public static void register(Registrar registrar) {
        var ring = Somnium.id("item.spectral_hand_bell.ring");
        HAND_BELL_RING = registrar.register(BuiltInRegistries.SOUND_EVENT, ring, () -> SoundEvent.createVariableRangeEvent(ring));
        SPECTRAL_HAND_BELL = item(registrar, "spectral_hand_bell", SpectralHandBellItem::new, new Item.Properties().stacksTo(1).useCooldown(HAND_BELL_COOLDOWN_SECONDS));
        STELLAR_MEMBRANE = item(registrar, "stellar_membrane", Item::new, new Item.Properties());
        WAKEFULNESS_ESSENCE = item(registrar, "wakefulness_essence", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
        SPECTRAL_GEAR = item(registrar, "spectral_gear", Item::new, new Item.Properties());
        WakefulnessItems.register(registrar);
        WAKEFULNESS_CRYSTAL = item(registrar, "wakefulness_crystal", Item::new, new Item.Properties());
        registrar.creativeTab(Somnium.id("somnium"), () -> new ItemStack(SomniumBlocks.NIGHTMARE_BED));
    }

    public static Item item(Registrar registrar, String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        var id = Somnium.id(name);
        return registrar.<Item, Item>register(BuiltInRegistries.ITEM, id, () -> factory.apply(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }
}
