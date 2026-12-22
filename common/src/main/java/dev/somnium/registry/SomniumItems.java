package dev.somnium.registry;

import dev.somnium.Somnium;
import dev.somnium.item.SpectralHandBellItem;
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
    public static SoundEvent HAND_BELL_RING;

    private SomniumItems() {}

    public static void register(Registrar registrar) {
        var ring = Somnium.id("item.spectral_hand_bell.ring");
        HAND_BELL_RING = registrar.register(BuiltInRegistries.SOUND_EVENT, ring, () -> SoundEvent.createVariableRangeEvent(ring));
        var bell = Somnium.id("spectral_hand_bell");
        SPECTRAL_HAND_BELL = registrar.<Item, Item>register(BuiltInRegistries.ITEM, bell, () -> new SpectralHandBellItem(
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, bell)).stacksTo(1).useCooldown(HAND_BELL_COOLDOWN_SECONDS)));
        registrar.creativeTab(Somnium.id("somnium"), () -> new ItemStack(SomniumBlocks.NIGHTMARE_BED));
    }
}
