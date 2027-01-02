package dev.somnium.registry;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

import dev.somnium.Somnium;
import dev.somnium.item.DreamHourglass;
import dev.somnium.item.OreGear;
import dev.somnium.item.ReturnPendulum;
import dev.somnium.item.SpectralHandBellItem;
import dev.somnium.item.WakefulnessItems;
import dev.somnium.platform.Registrar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import dev.somnium.item.AstralClock;
import dev.somnium.item.BogeymanHanger;
import net.minecraft.util.Unit;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class SomniumItems {
    private static final float HAND_BELL_COOLDOWN_SECONDS = 6; // 120 ticks

    public static Item SPECTRAL_HAND_BELL;
    public static Item WAKEFULNESS_CRYSTAL;
    public static Item STELLAR_MEMBRANE;
    public static Item CLOUD_MANTLE;
    public static Item DREAM_HOURGLASS;
    public static Item RETURN_PENDULUM;
    public static DataComponentType<Integer> HOURGLASS_USES;
    public static Item SPECTRAL_GEAR;
    public static Item WAKEFULNESS_ESSENCE;
    public static Item WEAVER_SPINDLE;
    public static Item MUSIC_DISC_INSOMNIA, MUSIC_DISC_VIGIL, HOUR_THREAD_TEMPLATE;
    public static Item ASTRAL_CLOCK;
    public static Item TWILIGHT_WINGS;
    public static Item BOGEYMAN_HANGER, PATCHED_BEAR, WINDING_KEY, CLOUD_SADDLE, SLUMBER_FEATHER, DREAM_JOURNAL, LOOSE_PAGE, SAND_POUCH, ECHO_WATCH, WATCHMAKER_LENS, POCKET_MIRROR;
    public static DataComponentType<Integer> LOOSE_PAGE_NUMBER;
    public static SoundEvent HAND_BELL_RING;

    private SomniumItems() {}

    public static void register(Registrar registrar) {
        var ring = Somnium.id("item.spectral_hand_bell.ring");
        HAND_BELL_RING = registrar.register(BuiltInRegistries.SOUND_EVENT, ring, () -> SoundEvent.createVariableRangeEvent(ring));
        SPECTRAL_HAND_BELL = item(registrar, "spectral_hand_bell", SpectralHandBellItem::new, described("item.somnium_insomnia_plane.spectral_hand_bell", 2).stacksTo(1).useCooldown(HAND_BELL_COOLDOWN_SECONDS));
        HOURGLASS_USES = registrar.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Somnium.id("hourglass_uses"), () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.intRange(1, DreamHourglass.USES)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        DREAM_HOURGLASS = item(registrar, "dream_hourglass", DreamHourglass::new, described("item.somnium_insomnia_plane.dream_hourglass", 2).stacksTo(1).component(HOURGLASS_USES, DreamHourglass.USES).useCooldown(DreamHourglass.COOLDOWN_SECONDS));
        STELLAR_MEMBRANE = item(registrar, "stellar_membrane", Item::new, new Item.Properties());
        WAKEFULNESS_ESSENCE = item(registrar, "wakefulness_essence", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
        CLOUD_MANTLE = item(registrar, "cloud_mantle", Item::new, described("item.somnium_insomnia_plane.cloud_mantle", 1).humanoidArmor(new ArmorMaterial(15, Map.of(ArmorType.CHESTPLATE, 3), 15, SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0,
            TagKey.create(Registries.ITEM, Somnium.id("repairs_cloud_mantle")), ResourceKey.create(EquipmentAssets.ROOT_ID, Somnium.id("cloud_mantle"))), ArmorType.CHESTPLATE));
        SPECTRAL_GEAR = item(registrar, "spectral_gear", Item::new, new Item.Properties());
        RETURN_PENDULUM = item(registrar, "return_pendulum", ReturnPendulum::new, described("item.somnium_insomnia_plane.return_pendulum", 2).durability(64).repairable(SPECTRAL_GEAR));
        OreGear.register(registrar);
        WakefulnessItems.register(registrar);
        WAKEFULNESS_CRYSTAL = item(registrar, "wakefulness_crystal", Item::new, new Item.Properties());
        WEAVER_SPINDLE = item(registrar, "weaver_spindle", Item::new, new Item.Properties().rarity(Rarity.EPIC));
        AstralClock.registerRule(registrar);
        ASTRAL_CLOCK = item(registrar, "astral_clock", AstralClock::new, described("item.somnium_insomnia_plane.astral_clock", 2).stacksTo(1).rarity(Rarity.EPIC));
        // Os mesmos componentes da Elytra, com o conserto trocado.
        TWILIGHT_WINGS = item(registrar, "twilight_wings", Item::new, described("item.somnium_insomnia_plane.twilight_wings", 3).durability(432).rarity(Rarity.EPIC).component(DataComponents.GLIDER, Unit.INSTANCE)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Somnium.id("twilight_wings"))).setDamageOnHurt(false).build())
            .dispensed(DispenseBehaviorIds.EQUIPMENT).repairable(STELLAR_MEMBRANE));
        var disc = Somnium.id("music_disc.insomnia");
        registrar.register(BuiltInRegistries.SOUND_EVENT, disc, () -> SoundEvent.createVariableRangeEvent(disc));
        MUSIC_DISC_INSOMNIA = item(registrar, "music_disc_insomnia", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, Somnium.id("insomnia"))));
        MUSIC_DISC_VIGIL = item(registrar, "music_disc_vigil", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, Somnium.id("vigil"))));
        HOUR_THREAD_TEMPLATE = item(registrar, "hour_thread_armor_trim_smithing_template", net.minecraft.world.item.SmithingTemplateItem::createArmorTrimTemplate, new Item.Properties().rarity(Rarity.EPIC));
        BOGEYMAN_HANGER = item(registrar, "bogeyman_hanger", BogeymanHanger::new, described("item.somnium_insomnia_plane.bogeyman_hanger", 2).durability(BogeymanHanger.USES).rarity(Rarity.EPIC));
        WINDING_KEY = item(registrar, "winding_key", dev.somnium.item.WindingKey::new, described("item.somnium_insomnia_plane.winding_key", 2).durability(dev.somnium.item.WindingKey.USES).rarity(Rarity.EPIC).repairable(SPECTRAL_GEAR));
        SLUMBER_FEATHER = item(registrar, "slumber_feather", Item::new, new Item.Properties());
        SAND_POUCH = item(registrar, "sand_pouch", dev.somnium.item.SandPouch::new, described("item.somnium_insomnia_plane.sand_pouch", 2).durability(dev.somnium.item.SandPouch.USES).rarity(Rarity.EPIC));
        ECHO_WATCH = item(registrar, "echo_watch", dev.somnium.item.EchoWatch::new, described("item.somnium_insomnia_plane.echo_watch", 2).durability(dev.somnium.item.EchoWatch.USES).rarity(Rarity.EPIC).repairable(SPECTRAL_GEAR));
        POCKET_MIRROR = item(registrar, "pocket_mirror", dev.somnium.item.PocketMirror::new, described("item.somnium_insomnia_plane.pocket_mirror", 2).durability(dev.somnium.item.PocketMirror.USES).rarity(Rarity.EPIC).repairable(dev.somnium.item.OreGear.LUNARITE.ingot));
        WATCHMAKER_LENS = item(registrar, "watchmaker_lens", Item::new, described("item.somnium_insomnia_plane.watchmaker_lens", 2).stacksTo(1).rarity(Rarity.EPIC));
        DREAM_JOURNAL = item(registrar, "dream_journal", dev.somnium.journal.JournalItem::new, described("item.somnium_insomnia_plane.dream_journal", 1).stacksTo(1));
        LOOSE_PAGE_NUMBER = registrar.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Somnium.id("loose_page"), () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.intRange(1, dev.somnium.journal.Journal.LOOSE)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        LOOSE_PAGE = item(registrar, "loose_page", dev.somnium.journal.LoosePageItem::new, described("item.somnium_insomnia_plane.loose_page", 1));
        CLOUD_SADDLE = item(registrar, "cloud_saddle", Item::new, described("item.somnium_insomnia_plane.cloud_saddle", 1).stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.SADDLE).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
            .setAllowedEntities(SomniumEntities.MIST_RAM).setEquipOnInteract(true).setCanBeSheared(true).build()));
        PATCHED_BEAR = item(registrar, "patched_bear", dev.somnium.item.PatchedBearItem::new, described("item.somnium_insomnia_plane.patched_bear", 2).stacksTo(1).fireResistant());
        registrar.creativeTab(Somnium.id("somnium"), () -> new ItemStack(SomniumBlocks.NIGHTMARE_BED));
    }

    /** O que o item faz, em linhas curtas {@code <key>.desc.1}, {@code .2}...: a dica do jogo não quebra linha. */
    static Item.Properties described(String key, int lines) { return described(new Item.Properties(), key, lines); }

    public static Item.Properties described(Item.Properties properties, String key, int lines) {
        List<Component> lore = IntStream.rangeClosed(1, lines).<Component>mapToObj(line -> Component.translatable(key + ".desc." + line).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))).toList();
        return properties.component(DataComponents.LORE, new ItemLore(lore));
    }

    public static Item item(Registrar registrar, String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        var id = Somnium.id(name);
        return registrar.<Item, Item>register(BuiltInRegistries.ITEM, id, () -> factory.apply(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }
}
