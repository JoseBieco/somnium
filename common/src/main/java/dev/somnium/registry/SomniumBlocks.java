package dev.somnium.registry;

import java.util.function.Function;

import dev.somnium.Somnium;
import dev.somnium.block.AwakeningPortalBlock;
import dev.somnium.block.NightmareBedBlock;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class SomniumBlocks {
    public static Block DREAM_GRASS_BLOCK;
    public static Block DREAM_DIRT;
    public static Block DREAM_STONE;
    public static Block INSOMNIA_STONE;
    public static Block DREAM_PLANKS;
    public static Block DREAM_WOOL;
    public static Block NIGHTMARE_BED;
    public static Block AWAKENING_FRAME;
    public static Block AWAKENING_PORTAL;

    private SomniumBlocks() {}

    public static void register(Registrar registrar) {
        DREAM_GRASS_BLOCK = withItem(registrar, "dream_grass_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F).sound(BlockSoundSets.GRASS));
        DREAM_DIRT = withItem(registrar, "dream_dirt", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(0.5F).sound(BlockSoundSets.GRAVEL));
        DREAM_STONE = withItem(registrar, "dream_stone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE));
        INSOMNIA_STONE = withItem(registrar, "insomnia_stone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(2.0F, 6.0F).sound(BlockSoundSets.STONE));
        DREAM_PLANKS = withItem(registrar, "dream_planks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD).ignitedByLava());
        DREAM_WOOL = withItem(registrar, "dream_wool", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8F).sound(BlockSoundSets.WOOL).ignitedByLava());
        NIGHTMARE_BED = withItem(registrar, "nightmare_bed", NightmareBedBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2F).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava()
                .pushReaction(PushReaction.POPPED), new Item.Properties().stacksTo(1));
        AWAKENING_FRAME = block(registrar, "awakening_frame", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.STONE));
        AWAKENING_PORTAL = block(registrar, "awakening_portal", AwakeningPortalBlock::new,
            BlockBehaviour.Properties.of().noCollision().strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.GLASS)
                .lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE));
    }

    private static Block withItem(Registrar registrar, String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        return withItem(registrar, name, factory, properties, new Item.Properties());
    }

    private static Block withItem(Registrar registrar, String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
            Item.Properties itemProperties) {
        Block block = block(registrar, name, factory, properties);
        registrar.<Item, Item>register(BuiltInRegistries.ITEM, Somnium.id(name), () -> new BlockItem(block,
            itemProperties.useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, Somnium.id(name)))));
        return block;
    }

    private static Block block(Registrar registrar, String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        return registrar.<Block, Block>register(BuiltInRegistries.BLOCK, Somnium.id(name),
            () -> factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, Somnium.id(name)))));
    }
}
