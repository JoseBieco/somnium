package dev.somnium.registry;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.Somnium;
import dev.somnium.block.BedsideTableBlock;
import dev.somnium.block.FurnitureBlockEntity;
import dev.somnium.block.PictureFrameBlock;
import dev.somnium.block.SmallMusicBoxBlock;
import dev.somnium.block.SmallMusicBoxBlockEntity;
import dev.somnium.block.WardrobeBlock;
import dev.somnium.block.LightStrandBlock;
import dev.somnium.block.AwakeningPortalBlock;
import dev.somnium.block.DenseCloudBlock;
import dev.somnium.block.DialStoneBlock;
import dev.somnium.block.DreamCatcherBlock;
import dev.somnium.block.DreamGrassBlock;
import dev.somnium.block.DreamPlanksBlock;
import dev.somnium.block.FurnitureBlock;
import dev.somnium.block.DawnHubBlock;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.block.GiantLavenderBlock;
import dev.somnium.block.MusicBoxBlock;
import dev.somnium.block.NightLightBlock;
import dev.somnium.block.PlushBlock;
import dev.somnium.block.NightmareBedBlock;
import dev.somnium.block.RisingBlock;
import dev.somnium.block.SpectralCobwebBlock;
import dev.somnium.block.SpectralLavenderBlock;
import dev.somnium.block.ThinBranchBlock;
import dev.somnium.block.StrippableLogBlock;
import dev.somnium.block.WeaverAltarBlock;
import dev.somnium.block.WeaverHeadBlock;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.entity.LavenderWard;
import dev.somnium.platform.Registrar;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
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

    public static Block DREAM_CATCHER;
    public static Block DENSE_CLOUD;
    public static Block SPECTRAL_LAVENDER;
    public static Block GIANT_SPECTRAL_LAVENDER;
    public static Block DREAM_LOG;
    public static Block STRIPPED_DREAM_LOG;
    public static Block DREAM_WOOD;
    public static Block STRIPPED_DREAM_WOOD;
    public static Block DREAM_STAIRS;
    public static Block DREAM_SLAB;
    public static Block DREAM_FENCE;
    public static Block DREAM_FENCE_GATE;
    public static Block DREAM_DOOR;
    public static Block DREAM_TRAPDOOR;
    public static Block DREAM_BUTTON;
    public static Block DREAM_PRESSURE_PLATE;
    public static Block DREAM_LEAVES;
    public static Block DREAM_SAPLING;

    public static Block PARALYSIS_LOG;
    public static Block PARALYSIS_WOOD;
    public static Block PARALYSIS_BRANCH;
    public static Block PARALYSIS_PLANKS;
    public static Block PARALYSIS_STAIRS;
    public static Block PARALYSIS_SLAB;
    public static Block PARALYSIS_FENCE;
    public static Block POLISHED_INSOMNIA_STONE;
    public static Block INSOMNIA_BRICKS;
    public static Block INSOMNIA_BRICK_STAIRS;
    public static Block INSOMNIA_BRICK_SLAB;
    public static Block INSOMNIA_BRICK_WALL;
    public static Block SPECTRAL_COBWEB;
    public static Block PALE_FINGERS;
    public static Block SLEEPLESS_EYE;
    public static Block LIGHT_STRAND;
    public static Block DREAM_TALL_GRASS;
    public static Block CLOCK_HAND;
    public static Block STONE_GEAR;
    public static Block WAKEFULNESS_ORE;
    public static Block LUNARITE_ORE;
    public static Block RAW_LUNARITE_BLOCK;
    public static Block LUNARITE_BLOCK;
    public static Block UMBRITE_ORE;
    public static Block RAW_UMBRITE_BLOCK;
    public static Block UMBRITE_BLOCK;
    public static Block SOLID_MIST;
    public static Block TIME_SAND, SUSPENDED_DUST;

    public static Block DIAL_STONE;
    public static Block WEAVER_ALTAR;
    public static Block WEAVER_COCOON;

    public static final ResourceKey<Feature> DREAM_TREE = ResourceKey.create(Registries.FEATURE, Somnium.id("dream_tree"));
    private static final TreeGrower DREAM_TREE_GROWER = new TreeGrower(
        WeightedList.of(DREAM_TREE), WeightedList.of(), WeightedList.of(), null);

    public static Block BOGEYMAN_HOOD, BOGEYMAN_PLUSH, NIGHT_LIGHT;

    /** Clareira falsa. */
    public static Block FALSE_AWAKENING_FRAME, FALSE_AWAKENING_PORTAL, FALSE_HEART, FALSE_DOOR, FALSE_CHEST;
    public static BlockEntityType<dev.somnium.falseawakening.FalseHeartBlockEntity> FALSE_HEART_ENTITY;
    public static final java.util.Map<dev.somnium.falseawakening.Odd, Block> ODD = new java.util.EnumMap<>(dev.somnium.falseawakening.Odd.class);

    private SomniumBlocks() {}

    public static Block WEAVER_HEAD, AWAKENED_WEAVER_HEAD;
    public static BlockEntityType<WeaverAltarBlockEntity> WEAVER_ALTAR_ENTITY;
    /** Quarto Gigante. Os {@code SEALED_*} têm o desenho dos blocos do jogador, mas não quebram. */
    public static Block SEALED_PLANKS;
    public static Block SEALED_STRIPED_WALLPAPER;
    public static Block SEALED_FADED_WALLPAPER;
    public static Block SEALED_WINDOW;
    public static Block SEALED_PATCHWORK;
    public static Block SEALED_LETTER_BLOCK;
    public static Block SEALED_BOOKS;
    public static Block SEALED_PILLOW;
    public static Block GIANT_ROCKING_HORSE;
    public static Block STRIPED_WALLPAPER;
    public static Block FADED_WALLPAPER;
    public static Block LIT_WINDOW;
    public static Block PATCHWORK;
    public static Block LETTER_BLOCK;
    public static Block GIANT_LAMP;
    public static Block MUSIC_BOX;
    public static BlockEntityType<MusicBoxBlockEntity> MUSIC_BOX_ENTITY;
    public static Block DAWN_HUB;
    public static BlockEntityType<dev.somnium.boss.waker.DawnHubBlockEntity> DAWN_HUB_ENTITY;
    public static Block MIRROR_HUB, MIRROR_PANE, LAKE_MIRROR, HOUSE_PROP;
    public static Block SILVER_FRAME, PALE_PANEL, DUSK_PANEL, STANDING_MIRROR, DOUBLE_PLUSH;
    public static BlockEntityType<dev.somnium.block.StandingMirrorBlockEntity> STANDING_MIRROR_ENTITY;
    public static BlockEntityType<dev.somnium.block.DoublePlushBlockEntity> DOUBLE_PLUSH_ENTITY;
    public static BlockEntityType<dev.somnium.boss.mirror.MirrorHubBlockEntity> MIRROR_HUB_ENTITY;
    public static Block WATCH_HUB, ROSE_GLASS, WATCH_DRAWER, STILL_PROP;
    public static Block STILL_GLASS_SUN, STILL_GLASS_MOON, STILL_GLASS_EYE, CATHEDRAL_TRACERY, STILL_CANDLE, TICKING_DRAWER;
    public static Block WATCHMAKER_LOUPES, WATCHMAKER_PLUSH;
    public static BlockEntityType<dev.somnium.boss.watchmaker.WatchHubBlockEntity> WATCH_HUB_ENTITY;
    public static Block SAND_HUB, SAND_FOUNTAIN, SAND_SPIRE, SAND_PAIL, CASTLE_SLIDE;
    public static Block CASTLE_SAND_BRICKS, CASTLE_SAND_BRICK_STAIRS, CASTLE_SAND_BRICK_SLAB, CASTLE_SAND_BRICK_WALL, MOLDED_CASTLE_SAND, WET_CASTLE_SAND, SHELL_LAMP, POPSICLE_PLANKS;
    public static Block PAINTED_PARASOL, GALLERY_PARASOL, SANDMAN_NIGHTCAP, SANDMAN_PLUSH;
    public static BlockEntityType<dev.somnium.boss.sandman.SandHubBlockEntity> SAND_HUB_ENTITY;

    /** Torre da Alvorada. */
    public static Block DAWN_BRICKS, DAWN_BRICK_STAIRS, DAWN_BRICK_SLAB, DAWN_BRICK_WALL, CHISELED_DAWN_BRICKS, DAWN_PILLAR, DAWN_GLASS, ENAMEL_BLOCK, CLOCK_FACE, BRASS_BLOCK, BRASS_GRATE, BRASS_TRIM, BRASS_LAMP, ALARM_CLOCK, WAKER_PLUSH, DAWN_CHEST;
    public static BlockEntityType<dev.somnium.block.ClockBlockEntity> CLOCK_ENTITY;

    public static Block MIST_RAM_PLUSH, SENTINEL_PLUSH, OWL_PLUSH, WEAVER_PLUSH;

    /** Casarão dos Armários. */
    public static Block TORN_WALLPAPER, CHECKERED_TILES, PORCELAIN_TILES, PICTURE_FRAME, WARDROBE, BEDSIDE_TABLE, SMALL_MUSIC_BOX;
    public static BlockEntityType<FurnitureBlockEntity> FURNITURE_ENTITY;
    public static BlockEntityType<SmallMusicBoxBlockEntity> SMALL_MUSIC_BOX_ENTITY;

    public static void register(Registrar registrar) {
        DREAM_GRASS_BLOCK = withItem(registrar, "dream_grass_block", p -> new DreamGrassBlock(p, ResourceKey.create(Registries.BLOCK, Somnium.id("dream_dirt"))),
            BlockBehaviour.Properties.of().randomTicks().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F).sound(BlockSoundSets.GRASS));
        DREAM_DIRT = withItem(registrar, "dream_dirt", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(0.5F).sound(BlockSoundSets.GRAVEL));
        DREAM_STONE = withItem(registrar, "dream_stone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE));
        INSOMNIA_STONE = withItem(registrar, "insomnia_stone", Block::new, insomnia());
        DREAM_PLANKS = withItem(registrar, "dream_planks", DreamPlanksBlock::new, wood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_WOOL = withItem(registrar, "dream_wool", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8F).sound(BlockSoundSets.WOOL).ignitedByLava(), fuel(ContextIntProviders.COOKING_TIME_WOOL));
        NIGHTMARE_BED = withItem(registrar, "nightmare_bed", NightmareBedBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2F).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava()
                .pushReaction(PushReaction.POPPED), new Item.Properties().stacksTo(1));
        AWAKENING_FRAME = block(registrar, "awakening_frame", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.STONE));
        AWAKENING_PORTAL = block(registrar, "awakening_portal", AwakeningPortalBlock::new,
            BlockBehaviour.Properties.of().noCollision().strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.GLASS)
                .lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE));

        FALSE_AWAKENING_FRAME = block(registrar, "false_awakening_frame", Block::new, arena().mapColor(MapColor.GOLD));
        FALSE_AWAKENING_PORTAL = block(registrar, "false_awakening_portal", p -> new AwakeningPortalBlock(p) {
            /** Nem faísca nem tilintar: aqui nada faz som. */
            @Override
            public void animateTick(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {}
        }, arena().noCollision().sound(BlockSoundSets.GLASS).lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE));
        FALSE_HEART = block(registrar, "false_heart", dev.somnium.falseawakening.FalseHeartBlock::new, arena());
        FALSE_HEART_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("false_heart"), () -> new BlockEntityType<>(dev.somnium.falseawakening.FalseHeartBlockEntity::new, Set.of(FALSE_HEART)));
        FALSE_DOOR = block(registrar, "false_door", dev.somnium.falseawakening.FalseDoorBlock::new, arena().sound(BlockSoundSets.WOOD).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        FALSE_CHEST = block(registrar, "false_chest", dev.somnium.falseawakening.FalseChestBlock::new, arena().sound(BlockSoundSets.WOOD).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        for (var odd : dev.somnium.falseawakening.Odd.values()) ODD.put(odd, block(registrar, "false_" + odd.id, p -> new dev.somnium.falseawakening.OddBlock(odd, p), odd(odd)));

        STRIPPED_DREAM_LOG = withItem(registrar, "stripped_dream_log", RotatedPillarBlock::new, wood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        STRIPPED_DREAM_WOOD = withItem(registrar, "stripped_dream_wood", RotatedPillarBlock::new, wood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_LOG = withItem(registrar, "dream_log", p -> new StrippableLogBlock(() -> STRIPPED_DREAM_LOG, p), wood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_WOOD = withItem(registrar, "dream_wood", p -> new StrippableLogBlock(() -> STRIPPED_DREAM_WOOD, p), wood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        // As chaves vazias criam subclasses: os construtores destes blocos são protegidos no jogo.
        DREAM_STAIRS = withItem(registrar, "dream_stairs", p -> new StairBlock(DREAM_PLANKS.defaultBlockState(), p) {}, wood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_SLAB = withItem(registrar, "dream_slab", SlabBlock::new, wood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
        DREAM_FENCE = withItem(registrar, "dream_fence", FenceBlock::new, wood().forceSolidOn().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_FENCE_GATE = withItem(registrar, "dream_fence_gate", p -> new FenceGateBlock(WoodType.OAK, p), wood().forceSolidOn().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_DOOR = withItem(registrar, "dream_door", p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p) {},
            wood().strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED), fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
        DREAM_TRAPDOOR = withItem(registrar, "dream_trapdoor", p -> new TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p) {},
            wood().strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_BUTTON = withItem(registrar, "dream_button", p -> new ButtonBlock(BlockSetType.DEFAULT_WOOD, 30, p) {},
            BlockBehaviour.Properties.of().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED), fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
        DREAM_PRESSURE_PLATE = withItem(registrar, "dream_pressure_plate", p -> new PressurePlateBlock(BlockSetType.DEFAULT_WOOD, p) {},
            wood().forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        DREAM_LEAVES = withItem(registrar, "dream_leaves", p -> new UntintedParticleLeavesBlock(0.05F, ParticleTypes.CHERRY_LEAVES, Optional.empty(), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.2F).randomTicks().sound(BlockSoundSets.CHERRY_LEAVES).noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false)
                .ignitedByLava().pushReaction(PushReaction.POPPED), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
        DREAM_SAPLING = withItem(registrar, "dream_sapling", p -> new SaplingBlock(DREAM_TREE_GROWER, p) {},
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).noCollision().randomTicks().instabreak().sound(BlockSoundSets.CHERRY_LEAVES)
                .pushReaction(PushReaction.POPPED), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
        DENSE_CLOUD = withItem(registrar, "dense_cloud", DenseCloudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4F).sound(BlockSoundSets.WOOL));
        SPECTRAL_LAVENDER = withItem(registrar, "spectral_lavender", SpectralLavenderBlock::new, flower(), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
        GIANT_SPECTRAL_LAVENDER = withItem(registrar, "giant_spectral_lavender", GiantLavenderBlock::new, flower(), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
        DREAM_CATCHER = withItem(registrar, "dream_catcher", DreamCatcherBlock::new,
            wood().noCollision().strength(0.4F).noOcclusion().pushReaction(PushReaction.POPPED), SomniumItems.described("block.somnium_insomnia_plane.dream_catcher", 1));
        registrar.pointOfInterest(DreamCatcherBlock.POI, DREAM_CATCHER);
        registrar.pointOfInterest(LavenderWard.POI, SPECTRAL_LAVENDER);

        PARALYSIS_LOG = withItem(registrar, "paralysis_log", RotatedPillarBlock::new, deadWood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        PARALYSIS_WOOD = withItem(registrar, "paralysis_wood", RotatedPillarBlock::new, deadWood().strength(2.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        PARALYSIS_BRANCH = withItem(registrar, "paralysis_branch", ThinBranchBlock::new, deadWood().strength(0.8F).noOcclusion(), fuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
        PARALYSIS_PLANKS = withItem(registrar, "paralysis_planks", Block::new, deadWood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        PARALYSIS_STAIRS = withItem(registrar, "paralysis_stairs", p -> new StairBlock(PARALYSIS_PLANKS.defaultBlockState(), p) {}, deadWood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        PARALYSIS_SLAB = withItem(registrar, "paralysis_slab", SlabBlock::new, deadWood().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
        PARALYSIS_FENCE = withItem(registrar, "paralysis_fence", FenceBlock::new, deadWood().forceSolidOn().strength(2.0F, 3.0F), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));

        POLISHED_INSOMNIA_STONE = withItem(registrar, "polished_insomnia_stone", Block::new, insomnia());
        INSOMNIA_BRICKS = withItem(registrar, "insomnia_bricks", Block::new, insomnia());
        INSOMNIA_BRICK_STAIRS = withItem(registrar, "insomnia_brick_stairs", p -> new StairBlock(INSOMNIA_BRICKS.defaultBlockState(), p) {}, insomnia());
        INSOMNIA_BRICK_SLAB = withItem(registrar, "insomnia_brick_slab", SlabBlock::new, insomnia());
        INSOMNIA_BRICK_WALL = withItem(registrar, "insomnia_brick_wall", WallBlock::new, insomnia().forceSolidOn());
        STONE_GEAR = withItem(registrar, "stone_gear", RotatedPillarBlock::new, insomnia().mapColor(MapColor.COLOR_GRAY));
        WAKEFULNESS_ORE = withItem(registrar, "wakefulness_ore", p -> new DropExperienceBlock(UniformInt.of(3, 7), p), insomnia().strength(3.0F, 3.0F));
        LUNARITE_ORE = withItem(registrar, "lunarite_ore", Block::new, mineral(MapColor.COLOR_LIGHT_GRAY, 3, false));
        RAW_LUNARITE_BLOCK = withItem(registrar, "raw_lunarite_block", Block::new, mineral(MapColor.COLOR_LIGHT_BLUE, 5, false));
        LUNARITE_BLOCK = withItem(registrar, "lunarite_block", Block::new, mineral(MapColor.COLOR_LIGHT_BLUE, 5, true));
        UMBRITE_ORE = withItem(registrar, "umbrite_ore", Block::new, mineral(MapColor.COLOR_BLACK, 3, false));
        RAW_UMBRITE_BLOCK = withItem(registrar, "raw_umbrite_block", Block::new, mineral(MapColor.COLOR_PURPLE, 5, false));
        UMBRITE_BLOCK = withItem(registrar, "umbrite_block", Block::new, mineral(MapColor.COLOR_PURPLE, 5, true));
        SOLID_MIST = withItem(registrar, "solid_mist", p -> new HalfTransparentBlock(p) {}, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
            .strength(0.3F).sound(BlockSoundSets.WOOL).noCollision().noOcclusion());
        SUSPENDED_DUST = withItem(registrar, "suspended_dust", properties -> new Block(properties) {
            /** Quem cai nela não se fere. */
            @Override
            public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) { entity.causeFallDamage(fallDistance, 0, level.damageSources().fall()); }
        }, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.4F).sound(BlockSoundSets.WOOL));
        TIME_SAND = withItem(registrar, "time_sand", RisingBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(BlockSoundSets.SAND));
        // Crescem onde a Lavanda cresce. Sem luz de verdade: qualquer luz impediria os mobs de nascer.
        PALE_FINGERS = withItem(registrar, "pale_fingers", SpectralLavenderBlock::new, flower().lightLevel(state -> 0), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
        SLEEPLESS_EYE = withItem(registrar, "sleepless_eye", SpectralLavenderBlock::new, flower().lightLevel(state -> 0), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
        CLOCK_HAND = withItem(registrar, "clock_hand", SpectralLavenderBlock::new, flower().lightLevel(state -> 0).mapColor(MapColor.GOLD).sound(BlockSoundSets.CHAIN));
        DREAM_TALL_GRASS = withItem(registrar, "dream_tall_grass", SpectralLavenderBlock::new, flower().lightLevel(state -> 0).mapColor(MapColor.COLOR_LIGHT_BLUE).replaceable(),
            new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
        LIGHT_STRAND = withItem(registrar, "light_strand", LightStrandBlock::new, flower().lightLevel(state -> 6).sound(BlockSoundSets.CHERRY_LEAVES), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
        SPECTRAL_COBWEB = withItem(registrar, "spectral_cobweb", SpectralCobwebBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).sound(BlockSoundSets.COBWEB).forceSolidOn().noCollision().strength(4.0F).pushReaction(PushReaction.POPPED));

        DIAL_STONE = block(registrar, "dial_stone", DialStoneBlock::new, arena().mapColor(MapColor.COLOR_GRAY));
        WEAVER_ALTAR = block(registrar, "weaver_altar", WeaverAltarBlock::new, arena().mapColor(MapColor.GOLD));
        WEAVER_ALTAR_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("weaver_altar"), () -> new BlockEntityType<>(WeaverAltarBlockEntity::new, Set.of(WEAVER_ALTAR)));
        WEAVER_HEAD = withItem(registrar, "weaver_head", WeaverHeadBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1).sound(BlockSoundSets.BONE_BLOCK).noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.HEAD));
        AWAKENED_WEAVER_HEAD = withItem(registrar, "awakened_weaver_head", WeaverHeadBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1).sound(BlockSoundSets.BONE_BLOCK).noOcclusion().lightLevel(state -> 5).pushReaction(PushReaction.POPPED), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.HEAD));
        WEAVER_COCOON = block(registrar, "weaver_cocoon", Block::new, arena().mapColor(MapColor.COLOR_PURPLE).sound(BlockSoundSets.WOOL));

        SEALED_PLANKS = block(registrar, "sealed_planks", Block::new, arena().mapColor(MapColor.COLOR_BLACK).sound(BlockSoundSets.WOOD));
        SEALED_STRIPED_WALLPAPER = block(registrar, "sealed_striped_wallpaper", Block::new, arena().mapColor(MapColor.TERRACOTTA_CYAN).sound(BlockSoundSets.WOOD));
        SEALED_FADED_WALLPAPER = block(registrar, "sealed_faded_wallpaper", Block::new, arena().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).sound(BlockSoundSets.WOOD));
        SEALED_WINDOW = block(registrar, "sealed_window", Block::new, arena().mapColor(MapColor.COLOR_ORANGE).sound(BlockSoundSets.GLASS).lightLevel(state -> 3));
        SEALED_PATCHWORK = block(registrar, "sealed_patchwork", Block::new, arena().mapColor(MapColor.TERRACOTTA_RED).sound(BlockSoundSets.WOOL));
        SEALED_LETTER_BLOCK = block(registrar, "sealed_letter_block", Block::new, arena().mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD));
        SEALED_BOOKS = block(registrar, "sealed_books", Block::new, arena().mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD));
        SEALED_PILLOW = block(registrar, "sealed_pillow", Block::new, arena().mapColor(MapColor.WOOL).sound(BlockSoundSets.WOOL));
        GIANT_ROCKING_HORSE = block(registrar, "giant_rocking_horse", FurnitureBlock::new, arena().mapColor(MapColor.TERRACOTTA_CYAN).sound(BlockSoundSets.WOOD).noOcclusion());
        STRIPED_WALLPAPER = withItem(registrar, "striped_wallpaper", Block::new, wood().mapColor(MapColor.TERRACOTTA_CYAN).strength(2.0F, 3.0F));
        FADED_WALLPAPER = withItem(registrar, "faded_wallpaper", Block::new, wood().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).strength(2.0F, 3.0F));
        LETTER_BLOCK = withItem(registrar, "letter_block", Block::new, wood().mapColor(MapColor.WOOD).strength(2.0F, 3.0F));
        LIT_WINDOW = withItem(registrar, "lit_window", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.3F).sound(BlockSoundSets.GLASS).lightLevel(state -> BogeymanRules.LIT - 1));
        BOGEYMAN_HOOD = withItem(registrar, "bogeyman_hood", properties -> new PlushBlock(PlushBlock.HOOD, "bogeyman", properties), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.5F).sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.HEAD));
        BOGEYMAN_PLUSH = withItem(registrar, "bogeyman_plush", properties -> new PlushBlock(PlushBlock.PLUSH, "bogeyman", properties), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.5F).sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
        NIGHT_LIGHT = withItem(registrar, "night_light", NightLightBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.5F).sound(BlockSoundSets.LANTERN).noOcclusion().pushReaction(PushReaction.POPPED).lightLevel(state -> state.getValue(NightLightBlock.LIT) ? 12 : 0),
            SomniumItems.described("block.somnium_insomnia_plane.night_light", 2).rarity(net.minecraft.world.item.Rarity.RARE));
        registrar.pointOfInterest(NightLightBlock.POI, NIGHT_LIGHT);
        PATCHWORK = withItem(registrar, "patchwork", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(0.8F).sound(BlockSoundSets.WOOL).ignitedByLava());
        GIANT_LAMP = block(registrar, "giant_lamp", GiantLampBlock::new, arena().mapColor(MapColor.GOLD).sound(BlockSoundSets.LANTERN).noOcclusion()
            .lightLevel(state -> state.getValue(GiantLampBlock.LIT) && state.getValue(GiantLampBlock.PART) == 0 ? 15 : 0));
        MUSIC_BOX = block(registrar, "music_box", MusicBoxBlock::new, arena().mapColor(MapColor.TERRACOTTA_CYAN).sound(BlockSoundSets.WOOD).noOcclusion());
        MUSIC_BOX_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("music_box"), () -> new BlockEntityType<>(MusicBoxBlockEntity::new, Set.of(MUSIC_BOX)));
        DAWN_HUB = block(registrar, "dawn_hub", DawnHubBlock::new, arena().mapColor(MapColor.GOLD));
        MIRROR_HUB = block(registrar, "mirror_hub", dev.somnium.block.MirrorHubBlock::new, arena().mapColor(MapColor.GOLD).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(state -> 6));
        MIRROR_HUB_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("mirror_hub"), () -> new BlockEntityType<>(dev.somnium.boss.mirror.MirrorHubBlockEntity::new, Set.of(MIRROR_HUB)));
        MIRROR_PANE = block(registrar, "mirror_pane", dev.somnium.block.MirrorPaneBlock::new, arena().sound(BlockSoundSets.GLASS).noOcclusion());
        LAKE_MIRROR = block(registrar, "lake_mirror", dev.somnium.block.LakeMirrorBlock::new, arena().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(state -> 5));
        HOUSE_PROP = block(registrar, "house_prop", dev.somnium.block.HousePropBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5F).noLootTable().sound(BlockSoundSets.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
        SILVER_FRAME = withItem(registrar, "silver_frame", p -> new HalfTransparentBlock(p) {}, wood().mapColor(MapColor.METAL).noOcclusion().isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
        PALE_PANEL = withItem(registrar, "pale_panel", Block::new, wood().mapColor(MapColor.QUARTZ));
        DUSK_PANEL = withItem(registrar, "dusk_panel", Block::new, wood().mapColor(MapColor.COLOR_PURPLE));
        STANDING_MIRROR = withItem(registrar, "standing_mirror", dev.somnium.block.StandingMirrorBlock::new, wood().mapColor(MapColor.METAL).sound(BlockSoundSets.GLASS).noOcclusion().pushReaction(PushReaction.IMMOVEABLE), SomniumItems.described("block.somnium_insomnia_plane.standing_mirror", 1).rarity(net.minecraft.world.item.Rarity.EPIC));
        STANDING_MIRROR_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("standing_mirror"), () -> new BlockEntityType<>(dev.somnium.block.StandingMirrorBlockEntity::new, Set.of(STANDING_MIRROR)));
        DOUBLE_PLUSH = withItem(registrar, "double_plush", dev.somnium.block.DoublePlushBlock::new, plush(MapColor.WOOL), SomniumItems.described("block.somnium_insomnia_plane.double_plush", 1).rarity(net.minecraft.world.item.Rarity.RARE));
        DOUBLE_PLUSH_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("double_plush"), () -> new BlockEntityType<>(dev.somnium.block.DoublePlushBlockEntity::new, Set.of(DOUBLE_PLUSH)));
        WATCH_HUB = block(registrar, "watch_hub", dev.somnium.block.WatchHubBlock::new, arena().mapColor(MapColor.GOLD).sound(BlockSoundSets.WOOD).noOcclusion());
        WATCH_HUB_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("watch_hub"), () -> new BlockEntityType<>(dev.somnium.boss.watchmaker.WatchHubBlockEntity::new, Set.of(WATCH_HUB)));
        ROSE_GLASS = block(registrar, "rose_glass", dev.somnium.block.RoseGlassBlock::new, arena().mapColor(MapColor.COLOR_PURPLE).sound(BlockSoundSets.GLASS).lightLevel(state -> state.getValue(dev.somnium.block.RoseGlassBlock.LIT) ? 9 : 5));
        STILL_GLASS_SUN = stillGlass(registrar, "still_glass_sun", MapColor.COLOR_YELLOW);
        STILL_GLASS_MOON = stillGlass(registrar, "still_glass_moon", MapColor.COLOR_LIGHT_BLUE);
        STILL_GLASS_EYE = stillGlass(registrar, "still_glass_eye", MapColor.COLOR_PINK);
        CATHEDRAL_TRACERY = withItem(registrar, "cathedral_tracery", p -> new HalfTransparentBlock(p) {}, insomnia().noOcclusion().isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
        STILL_CANDLE = withItem(registrar, "still_candle", dev.somnium.block.StillCandleBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.1F).sound(BlockSoundSets.CANDLE).noOcclusion().lightLevel(state -> 12).pushReaction(PushReaction.POPPED));
        WATCH_DRAWER = block(registrar, "watch_drawer", dev.somnium.block.WatchDrawerBlock::new, arena().mapColor(MapColor.PODZOL).sound(BlockSoundSets.WOOD));
        STILL_PROP = block(registrar, "still_prop", dev.somnium.block.StillPropBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.3F).noLootTable().noCollision().noOcclusion().pushReaction(PushReaction.POPPED));
        WATCHMAKER_LOUPES = withItem(registrar, "watchmaker_loupes", properties -> new PlushBlock(PlushBlock.HOOD, "watchmaker", properties), plush(MapColor.GOLD), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.HEAD));
        WATCHMAKER_PLUSH = withItem(registrar, "watchmaker_plush", properties -> new PlushBlock(PlushBlock.PLUSH, "watchmaker", properties), plush(MapColor.STONE), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
        TICKING_DRAWER = withItem(registrar, "ticking_drawer", dev.somnium.block.TickingDrawerBlock::new, wood().mapColor(MapColor.PODZOL).strength(2.5F));
        SAND_HUB = block(registrar, "sand_hub", dev.somnium.block.SandHubBlock::new, arena().mapColor(MapColor.GOLD).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(state -> 7));
        SAND_HUB_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("sand_hub"), () -> new BlockEntityType<>(dev.somnium.boss.sandman.SandHubBlockEntity::new, Set.of(SAND_HUB)));
        SAND_FOUNTAIN = block(registrar, "sand_fountain", dev.somnium.block.SandFountainBlock::new, arena().mapColor(MapColor.SAND).noOcclusion());
        SAND_SPIRE = block(registrar, "sand_spire", dev.somnium.block.SandSpireBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6F).sound(BlockSoundSets.SAND).noLootTable().pushReaction(PushReaction.POPPED));
        SAND_PAIL = block(registrar, "sand_pail", dev.somnium.block.SandPailBlock::new, arena().mapColor(MapColor.COLOR_RED).sound(BlockSoundSets.WOOD).noOcclusion());
        CASTLE_SLIDE = block(registrar, "castle_slide", dev.somnium.block.SandSlideBlock::new, castle().mapColor(MapColor.DIRT).noLootTable().noOcclusion());
        CASTLE_SAND_BRICKS = withItem(registrar, "castle_sand_bricks", Block::new, castle());
        CASTLE_SAND_BRICK_STAIRS = withItem(registrar, "castle_sand_brick_stairs", p -> new StairBlock(CASTLE_SAND_BRICKS.defaultBlockState(), p) {}, castle());
        CASTLE_SAND_BRICK_SLAB = withItem(registrar, "castle_sand_brick_slab", SlabBlock::new, castle());
        CASTLE_SAND_BRICK_WALL = withItem(registrar, "castle_sand_brick_wall", WallBlock::new, castle().forceSolidOn());
        MOLDED_CASTLE_SAND = withItem(registrar, "molded_castle_sand", Block::new, castle());
        WET_CASTLE_SAND = withItem(registrar, "wet_castle_sand", Block::new, castle().mapColor(MapColor.DIRT));
        SHELL_LAMP = withItem(registrar, "shell_lamp", Block::new, castle().mapColor(MapColor.COLOR_PINK).lightLevel(state -> 15));
        POPSICLE_PLANKS = withItem(registrar, "popsicle_planks", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD).ignitedByLava(), fuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
        PAINTED_PARASOL = withItem(registrar, "painted_parasol", dev.somnium.block.ParasolBlock::new, plush(MapColor.COLOR_BLUE), SomniumItems.described("block.somnium_insomnia_plane.painted_parasol", 1).rarity(net.minecraft.world.item.Rarity.EPIC));
        GALLERY_PARASOL = block(registrar, "gallery_parasol", dev.somnium.block.ParasolBlock::new, arena().mapColor(MapColor.COLOR_BLUE).sound(BlockSoundSets.WOOL).noOcclusion());
        SANDMAN_NIGHTCAP = withItem(registrar, "sandman_nightcap", properties -> new PlushBlock(PlushBlock.HOOD, "sandman", properties), plush(MapColor.COLOR_BLUE), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.HEAD));
        SANDMAN_PLUSH = withItem(registrar, "sandman_plush", properties -> new dev.somnium.block.SandmanPlushBlock(properties), plush(MapColor.COLOR_BLUE), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
        DAWN_HUB_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("dawn_hub"), () -> new BlockEntityType<>(dev.somnium.boss.waker.DawnHubBlockEntity::new, Set.of(DAWN_HUB)));

        DAWN_CHEST = block(registrar, "dawn_chest", dev.somnium.block.DawnChestBlock::new, arena().mapColor(MapColor.TERRACOTTA_WHITE).sound(BlockSoundSets.WOOD).noOcclusion());
        DAWN_BRICKS = withItem(registrar, "dawn_bricks", Block::new, dawn());
        DAWN_BRICK_STAIRS = withItem(registrar, "dawn_brick_stairs", p -> new StairBlock(DAWN_BRICKS.defaultBlockState(), p) {}, dawn());
        DAWN_BRICK_SLAB = withItem(registrar, "dawn_brick_slab", SlabBlock::new, dawn());
        DAWN_BRICK_WALL = withItem(registrar, "dawn_brick_wall", WallBlock::new, dawn().forceSolidOn());
        CHISELED_DAWN_BRICKS = withItem(registrar, "chiseled_dawn_bricks", Block::new, dawn());
        DAWN_PILLAR = withItem(registrar, "dawn_pillar", RotatedPillarBlock::new, dawn());
        DAWN_GLASS = withItem(registrar, "dawn_glass", p -> new HalfTransparentBlock(p) {}, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.3F).sound(BlockSoundSets.GLASS).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
        ENAMEL_BLOCK = withItem(registrar, "enamel_block", Block::new, dawn().mapColor(MapColor.QUARTZ));
        CLOCK_FACE = withItem(registrar, "clock_face", dev.somnium.block.ClockFaceBlock::new, dawn().mapColor(MapColor.QUARTZ));
        BRASS_BLOCK = withItem(registrar, "brass_block", Block::new, brass());
        BRASS_GRATE = withItem(registrar, "brass_grate", p -> new HalfTransparentBlock(p) {}, brass().noOcclusion().isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
        BRASS_TRIM = withItem(registrar, "brass_trim", Block::new, brass());
        BRASS_LAMP = withItem(registrar, "brass_lamp", Block::new, brass().lightLevel(state -> 15));
        ALARM_CLOCK = withItem(registrar, "alarm_clock", dev.somnium.block.AlarmClockBlock::new, brass().strength(0.5F).noOcclusion().pushReaction(PushReaction.POPPED), SomniumItems.described("block.somnium_insomnia_plane.alarm_clock", 2).rarity(net.minecraft.world.item.Rarity.EPIC));
        WAKER_PLUSH = withItem(registrar, "waker_plush", properties -> new PlushBlock(PlushBlock.PLUSH, "waker", properties), BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.5F).sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
        CLOCK_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("clock"), () -> new BlockEntityType<>(dev.somnium.block.ClockBlockEntity::new, Set.of(CLOCK_FACE, ALARM_CLOCK)));

        MIST_RAM_PLUSH = withItem(registrar, "mist_ram_plush", properties -> new PlushBlock(PlushBlock.PLUSH, "ram", properties), plush(MapColor.SNOW));
        SENTINEL_PLUSH = withItem(registrar, "sentinel_plush", properties -> new dev.somnium.block.PosedPlushBlock(true, "sentinel", properties), plush(MapColor.STONE));
        OWL_PLUSH = withItem(registrar, "owl_plush", properties -> new dev.somnium.block.PosedPlushBlock(false, "owl", properties), plush(MapColor.SNOW));
        WEAVER_PLUSH = withItem(registrar, "weaver_plush", properties -> new PlushBlock(PlushBlock.PLUSH, "weaver", properties), plush(MapColor.COLOR_PURPLE), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));

        TORN_WALLPAPER = withItem(registrar, "torn_wallpaper", Block::new, wood().mapColor(MapColor.TERRACOTTA_CYAN).strength(2.0F, 3.0F));
        CHECKERED_TILES = withItem(registrar, "checkered_tiles", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE));
        PORCELAIN_TILES = withItem(registrar, "porcelain_tiles", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE));
        PICTURE_FRAME = withItem(registrar, "picture_frame", PictureFrameBlock::new, wood().mapColor(MapColor.WOOD).noCollision().noOcclusion().strength(0.5F).pushReaction(PushReaction.POPPED));
        WARDROBE = withItem(registrar, "wardrobe", WardrobeBlock::new, deadWood().strength(2.5F).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        BEDSIDE_TABLE = withItem(registrar, "bedside_table", BedsideTableBlock::new, deadWood().strength(2.5F).noOcclusion());
        SMALL_MUSIC_BOX = withItem(registrar, "small_music_box", SmallMusicBoxBlock::new, wood().mapColor(MapColor.TERRACOTTA_CYAN).strength(1).noOcclusion());
        FURNITURE_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("furniture"), () -> new BlockEntityType<>(FurnitureBlockEntity::new, Set.of(WARDROBE, BEDSIDE_TABLE, TICKING_DRAWER)));
        SMALL_MUSIC_BOX_ENTITY = registrar.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Somnium.id("small_music_box"), () -> new BlockEntityType<>(SmallMusicBoxBlockEntity::new, Set.of(SMALL_MUSIC_BOX)));

        registrar.flammable(TORN_WALLPAPER, 5, 20);
        for (Block block : new Block[] {PARALYSIS_PLANKS, PARALYSIS_STAIRS, PARALYSIS_SLAB, PARALYSIS_FENCE}) registrar.flammable(block, 5, 20);
        for (Block block : new Block[] {PARALYSIS_LOG, PARALYSIS_WOOD, PARALYSIS_BRANCH}) registrar.flammable(block, 5, 5);
        for (Block block : new Block[] {DREAM_PLANKS, DREAM_STAIRS, DREAM_SLAB, DREAM_FENCE, DREAM_FENCE_GATE, POPSICLE_PLANKS}) registrar.flammable(block, 5, 20);
        for (Block block : new Block[] {DREAM_LOG, STRIPPED_DREAM_LOG, DREAM_WOOD, STRIPPED_DREAM_WOOD}) registrar.flammable(block, 5, 5);
        for (Block block : new Block[] {DREAM_TALL_GRASS, LIGHT_STRAND}) registrar.flammable(block, 60, 100);
        for (Block block : new Block[] {STRIPED_WALLPAPER, FADED_WALLPAPER, LETTER_BLOCK}) registrar.flammable(block, 5, 20);
        registrar.flammable(PATCHWORK, 30, 60);
        registrar.flammable(DREAM_LEAVES, 30, 60);
        registrar.flammable(DREAM_WOOL, 30, 60);
    }

    private static Item.Properties fuel(ResourceKey<ContextIntProvider> time) { return new Item.Properties().cookingFuel(time); }

    private static BlockBehaviour.Properties flower() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollision().instabreak().sound(BlockSoundSets.GRASS).lightLevel(state -> 12)
            .pushReaction(PushReaction.POPPED);
    }

    private static BlockBehaviour.Properties mineral(MapColor color, float strength, boolean metal) {
        return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(strength, strength == 3 ? 3 : 6).sound(metal ? BlockSoundSets.METAL : BlockSoundSets.STONE);
    }

    private static BlockBehaviour.Properties insomnia() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(2.0F, 6.0F).sound(BlockSoundSets.STONE);
    }

    private static BlockBehaviour.Properties plush(MapColor color) { return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED); }

    private static BlockBehaviour.Properties dawn() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE);
    }

    private static BlockBehaviour.Properties brass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).requiresCorrectToolForDrops().strength(3.0F, 6.0F).sound(BlockSoundSets.COPPER);
    }

    /** Areia que não cai. */
    private static BlockBehaviour.Properties castle() { return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8F).sound(BlockSoundSets.SAND); }

    /** Nada quebra a arena, e ela não vira item. */
    private static BlockBehaviour.Properties arena() {
        return BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable().sound(BlockSoundSets.STONE).isValidSpawn((state, level, pos, type) -> false);
    }

    /** Os objetos do quarto falso não quebram: sem eles, a porta nunca teria o que esperar. */
    private static BlockBehaviour.Properties odd(dev.somnium.falseawakening.Odd odd) {
        var properties = arena().sound(BlockSoundSets.WOOD).pushReaction(PushReaction.IMMOVEABLE);
        return switch (odd) {
            case WINDOW -> properties.lightLevel(state -> new int[] {15, 11, 3, 3}[state.getValue(dev.somnium.falseawakening.OddBlock.PHASE)]);
            case BED -> properties.noOcclusion();
            case CANDLE -> properties.noOcclusion().noCollision().lightLevel(state -> 9);
            default -> properties.noOcclusion().noCollision();
        };
    }

    private static BlockBehaviour.Properties deadWood() { return wood().mapColor(MapColor.COLOR_BLACK); }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASS).sound(BlockSoundSets.WOOD).ignitedByLava();
    }

    private static Block stillGlass(Registrar registrar, String name, MapColor color) {
        return withItem(registrar, name, p -> new HalfTransparentBlock(p) {}, BlockBehaviour.Properties.of().mapColor(color).strength(0.3F).sound(BlockSoundSets.GLASS).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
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
