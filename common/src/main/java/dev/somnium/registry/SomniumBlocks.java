package dev.somnium.registry;

import java.util.function.Function;

import dev.somnium.Somnium;
import dev.somnium.block.AwakeningPortalBlock;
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
        AWAKENING_FRAME = block(registrar, "awakening_frame", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.STONE));
        AWAKENING_PORTAL = block(registrar, "awakening_portal", AwakeningPortalBlock::new,
            BlockBehaviour.Properties.of().noCollision().strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.GLASS)
                .lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE));
    }

    private static Block withItem(Registrar registrar, String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        Block block = block(registrar, name, factory, properties);
        registrar.<Item, Item>register(BuiltInRegistries.ITEM, Somnium.id(name), () -> new BlockItem(block,
            new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, Somnium.id(name)))));
        return block;
    }

    private static Block block(Registrar registrar, String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        return registrar.<Block, Block>register(BuiltInRegistries.BLOCK, Somnium.id(name),
            () -> factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, Somnium.id(name)))));
    }
}
