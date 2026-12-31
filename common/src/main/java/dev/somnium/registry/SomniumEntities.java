package dev.somnium.registry;

import dev.somnium.boss.awake.BorrowedPiece;
import dev.somnium.Somnium;
import dev.somnium.boss.InsomniaNeedle;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.TemporalWeb;
import dev.somnium.boss.WeaverClone;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.waker.ClockHand;
import dev.somnium.boss.waker.RollingGear;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerBird;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.entity.TowerPendulum;
import dev.somnium.boss.bogeyman.GrabbingArm;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.ShadowHand;
import dev.somnium.boss.bogeyman.ThrownHanger;
import dev.somnium.entity.AbyssalPhantom;
import dev.somnium.entity.BarkEye;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.entity.Cuckoo;
import dev.somnium.entity.CuckooBird;
import dev.somnium.entity.DistortedVex;
import dev.somnium.entity.EyeTear;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.entity.MistRam;
import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.entity.PendulumSpecter;
import dev.somnium.entity.RisingBlockEntity;
import dev.somnium.entity.SandBolt;
import dev.somnium.entity.SleeplessRam;
import dev.somnium.entity.Sleepwalker;
import dev.somnium.entity.Updraft;
import dev.somnium.entity.WindmillSails;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public final class SomniumEntities {
    public static EntityType<MistRam> MIST_RAM;
    public static EntityType<dev.somnium.entity.PillowOwl> PILLOW_OWL;
    public static EntityType<CloudAllay> CLOUD_ALLAY;
    public static EntityType<dev.somnium.entity.PatchedBear> PATCHED_BEAR;
    public static EntityType<MemoryFirefly> MEMORY_FIREFLY;
    public static EntityType<Updraft> UPDRAFT;
    public static EntityType<WindmillSails> WINDMILL_SAILS;
    public static EntityType<dev.somnium.entity.SleepingStatue> SLEEPING_STATUE;
    public static EntityType<RisingBlockEntity> RISING_BLOCK;
    public static EntityType<AbyssalPhantom> ABYSSAL_PHANTOM;
    public static EntityType<CrawlingPhantom> CRAWLING_PHANTOM;
    public static EntityType<SandBolt> SAND_BOLT;
    public static EntityType<DistortedVex> DISTORTED_VEX;
    public static EntityType<ParalysisSentinel> PARALYSIS_SENTINEL;
    public static EntityType<PendulumSpecter> PENDULUM_SPECTER;
    public static EntityType<Sleepwalker> SLEEPWALKER;
    public static EntityType<SleeplessRam> SLEEPLESS_RAM;
    public static EntityType<BarkEye> BARK_EYE;
    public static EntityType<EyeTear> EYE_TEAR;
    public static EntityType<Cuckoo> CUCKOO;
    public static EntityType<CuckooBird> CUCKOO_BIRD;
    public static EntityType<NightmareWeaver> NIGHTMARE_WEAVER;
    public static EntityType<WeaverClone> WEAVER_CLONE;
    public static EntityType<InsomniaNeedle> INSOMNIA_NEEDLE;
    public static EntityType<GrabbingArm> GRABBING_ARM;
    public static EntityType<ThrownHanger> THROWN_HANGER;
    public static EntityType<TemporalWeb> TEMPORAL_WEB;
    public static EntityType<Bogeyman> BOGEYMAN;
    public static EntityType<Hideout> HIDEOUT;
    public static EntityType<ShadowHand> SHADOW_HAND;
    public static EntityType<Waker> WAKER;
    public static EntityType<dev.somnium.boss.mirror.TheDouble> THE_DOUBLE;
    public static EntityType<dev.somnium.boss.mirror.Furniture> MIRROR_CHAIR, MIRROR_TABLE, MIRROR_LAMP, MIRROR_HOLE;
    public static EntityType<dev.somnium.boss.mirror.GlassShard> GLASS_SHARD;
    public static EntityType<dev.somnium.boss.mirror.GlassHand> GLASS_HAND;
    public static EntityType<dev.somnium.boss.watchmaker.Watchmaker> BLIND_WATCHMAKER;
    public static EntityType<dev.somnium.boss.watchmaker.MasterGear> MASTER_GEAR;
    public static EntityType<BorrowedPiece> WEAVER_BELL, WEAVER_GEAR, WEAVER_TIDE;
    public static EntityType<dev.somnium.boss.watchmaker.GreatPendulum> GREAT_PENDULUM;
    public static EntityType<dev.somnium.boss.watchmaker.FloorSpring> FLOOR_SPRING;
    public static EntityType<dev.somnium.boss.watchmaker.DrawerWatch> DRAWER_WATCH;
    public static EntityType<dev.somnium.boss.watchmaker.BigPincer> BIG_PINCER;
    public static EntityType<dev.somnium.boss.watchmaker.LateHour> LATE_HOUR;
    public static EntityType<dev.somnium.boss.sandman.Sandman> SANDMAN;
    public static EntityType<dev.somnium.boss.sandman.SandSheep> SAND_SHEEP;
    public static EntityType<dev.somnium.boss.sandman.Whirlpool> WHIRLPOOL;
    public static EntityType<dev.somnium.boss.sandman.SandWave> SAND_WAVE;
    public static EntityType<WakerPart> WAKER_PART;
    public static EntityType<ClockHand> CLOCK_HAND;
    public static EntityType<WakerBird> WAKER_BIRD;
    public static EntityType<RollingGear> ROLLING_GEAR;
    public static EntityType<TowerPendulum> TOWER_PENDULUM;
    public static EntityType<dev.somnium.entity.TowerGear> TOWER_GEAR;
    public static SoundEvent SENTINEL_STEP;
    /** Perto da chegada, o Sonho não traz hostis. */
    public static final int DREAM_SAFE_RADIUS = 200;

    private SomniumEntities() {}

    public static void register(Registrar registrar) {
        RISING_BLOCK = entity(registrar, "rising_block", EntityType.Builder.<RisingBlockEntity>of(RisingBlockEntity::new, MobCategory.MISC).noLootTable().sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20));

        SAND_BOLT = entity(registrar, "sand_bolt", EntityType.Builder.<SandBolt>of(SandBolt::new, MobCategory.MISC).noLootTable().sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(5));
        ABYSSAL_PHANTOM = monster(registrar, "abyssal_phantom", EntityType.Builder.of(AbyssalPhantom::new, MobCategory.MONSTER).sized(1.4F, 0.7F).eyeHeight(0.4F).clientTrackingRange(10), AbyssalPhantom.createAttributes());
        CRAWLING_PHANTOM = monster(registrar, "crawling_phantom", EntityType.Builder.of(CrawlingPhantom::new, MobCategory.MONSTER).sized(1.1F, 0.6F).eyeHeight(0.4F).clientTrackingRange(8), CrawlingPhantom.createAttributes());
        DISTORTED_VEX = monster(registrar, "distorted_vex", EntityType.Builder.of(DistortedVex::new, MobCategory.MONSTER).sized(0.5F, 0.9F).eyeHeight(0.65F).clientTrackingRange(8), DistortedVex.createAttributes());
        // Sem a marca do Pacífico: ela some sozinha, e as estátuas ficam.
        PARALYSIS_SENTINEL = hostile(registrar, "paralysis_sentinel", EntityType.Builder.of(ParalysisSentinel::new, MobCategory.MONSTER).sized(0.7F, 2.4F).eyeHeight(2.1F).clientTrackingRange(10), ParalysisSentinel.createAttributes(),
            (type, level, reason, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL && Monster.checkMonsterSpawnRules(type, level, reason, pos, random));
        PENDULUM_SPECTER = monster(registrar, "pendulum_specter", EntityType.Builder.of(PendulumSpecter::new, MobCategory.MONSTER).sized(0.8F, 2.2F).eyeHeight(1.8F).clientTrackingRange(8), PendulumSpecter.createAttributes());
        SLEEPWALKER = monster(registrar, "sleepwalker", EntityType.Builder.of(Sleepwalker::new, MobCategory.MONSTER).sized(0.6F, 1.9F).eyeHeight(1.65F).clientTrackingRange(8), Sleepwalker.createAttributes(), Sleepwalker::canSpawn);
        SLEEPLESS_RAM = monster(registrar, "sleepless_ram", EntityType.Builder.of(SleeplessRam::new, MobCategory.MONSTER).sized(0.9F, 1.3F).eyeHeight(1.2F).clientTrackingRange(10), SleeplessRam.createAttributes());
        BARK_EYE = monster(registrar, "bark_eye", EntityType.Builder.of(BarkEye::new, MobCategory.MONSTER).sized(0.8F, 0.8F).eyeHeight(0.4F).clientTrackingRange(8), BarkEye.createAttributes());
        EYE_TEAR = entity(registrar, "eye_tear", EntityType.Builder.<EyeTear>of(EyeTear::new, MobCategory.MISC).noLootTable().sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(5));
        CUCKOO = monster(registrar, "cuckoo", EntityType.Builder.of(Cuckoo::new, MobCategory.MONSTER).sized(0.9F, 1.4F).eyeHeight(0.95F).clientTrackingRange(8), Cuckoo.createAttributes());
        CUCKOO_BIRD = entity(registrar, "cuckoo_bird", EntityType.Builder.<CuckooBird>of(CuckooBird::new, MobCategory.MONSTER).sized(0.6F, 0.6F).fireImmune().notInPeaceful().noSave().noSummon().noLootTable().clientTrackingRange(8).updateInterval(1));
        NIGHTMARE_WEAVER = entity(registrar, "nightmare_weaver", EntityType.Builder.of(NightmareWeaver::new, MobCategory.MONSTER).sized(2.5F, 2.2F).eyeHeight(1.4F).fireImmune().notInPeaceful().noSave().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(NIGHTMARE_WEAVER, NightmareWeaver.createAttributes());
        WEAVER_CLONE = entity(registrar, "weaver_clone", EntityType.Builder.of(WeaverClone::new, MobCategory.MONSTER).sized(2.5F, 2.2F).eyeHeight(1.4F).fireImmune().notInPeaceful().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(WEAVER_CLONE, NightmareWeaver.createAttributes());
        INSOMNIA_NEEDLE = entity(registrar, "insomnia_needle", EntityType.Builder.<InsomniaNeedle>of(InsomniaNeedle::new, MobCategory.MISC).sized(0.4F, 0.4F).noSave().clientTrackingRange(6).updateInterval(2));
        TEMPORAL_WEB = entity(registrar, "temporal_web", EntityType.Builder.<TemporalWeb>of(TemporalWeb::new, MobCategory.MISC).sized(TemporalWeb.LENGTH, 1).fireImmune().noSave().clientTrackingRange(6));
        BOGEYMAN = entity(registrar, "bogeyman", EntityType.Builder.of(Bogeyman::new, MobCategory.MONSTER).sized(1.4F, 4.4F).eyeHeight(3.6F).fireImmune().notInPeaceful().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(BOGEYMAN, Bogeyman.createAttributes());
        HIDEOUT = entity(registrar, "hideout", EntityType.Builder.<Hideout>of(Hideout::new, MobCategory.MISC).sized(3, 6).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(20));
        SHADOW_HAND = entity(registrar, "shadow_hand", EntityType.Builder.<ShadowHand>of(ShadowHand::new, MobCategory.MISC).sized(1.2F, 0.8F).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(6).updateInterval(1));
        GRABBING_ARM = entity(registrar, "grabbing_arm", EntityType.Builder.<GrabbingArm>of(GrabbingArm::new, MobCategory.MISC).sized(1.2F, 1).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(6).updateInterval(1));
        THROWN_HANGER = entity(registrar, "thrown_hanger", EntityType.Builder.<ThrownHanger>of(ThrownHanger::new, MobCategory.MISC).sized(0.8F, 0.4F).noSummon().noLootTable().clientTrackingRange(6).updateInterval(1));
        WAKER = entity(registrar, "waker", EntityType.Builder.of(Waker::new, MobCategory.MONSTER).sized(1.9F, 3.2F).eyeHeight(2.2F).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(WAKER, Waker.createAttributes());
        THE_DOUBLE = entity(registrar, "the_double", EntityType.Builder.of(dev.somnium.boss.mirror.TheDouble::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(THE_DOUBLE, dev.somnium.boss.mirror.TheDouble.createAttributes());
        MIRROR_CHAIR = prop(registrar, "mirror_chair", dev.somnium.boss.mirror.Furniture::new, 0.9F, 1.4F);
        MIRROR_TABLE = prop(registrar, "mirror_table", dev.somnium.boss.mirror.Furniture::new, 1.2F, 1);
        MIRROR_LAMP = prop(registrar, "mirror_lamp", dev.somnium.boss.mirror.Furniture::new, 0.8F, 2);
        MIRROR_HOLE = prop(registrar, "mirror_hole", dev.somnium.boss.mirror.Furniture::new, 1.6F, 0.1F);
        GLASS_SHARD = prop(registrar, "glass_shard", dev.somnium.boss.mirror.GlassShard::new, 0.3F, 0.3F);
        GLASS_HAND = prop(registrar, "glass_hand", dev.somnium.boss.mirror.GlassHand::new, 1, 1);
        BLIND_WATCHMAKER = entity(registrar, "blind_watchmaker", EntityType.Builder.of(dev.somnium.boss.watchmaker.Watchmaker::new, MobCategory.MONSTER).sized(1.6F, 3.8F).eyeHeight(2.9F).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(BLIND_WATCHMAKER, dev.somnium.boss.watchmaker.Watchmaker.createAttributes());
        MASTER_GEAR = prop(registrar, "master_gear", dev.somnium.boss.watchmaker.MasterGear::new, 1.8F, 2.8F);
        GREAT_PENDULUM = prop(registrar, "great_pendulum", dev.somnium.boss.watchmaker.GreatPendulum::new, 1, 1);
        FLOOR_SPRING = prop(registrar, "floor_spring", dev.somnium.boss.watchmaker.FloorSpring::new, 1.2F, 0.4F);
        DRAWER_WATCH = prop(registrar, "drawer_watch", dev.somnium.boss.watchmaker.DrawerWatch::new, 0.9F, 1.1F);
        BIG_PINCER = prop(registrar, "big_pincer", dev.somnium.boss.watchmaker.BigPincer::new, 2, 4);
        LATE_HOUR = prop(registrar, "late_hour", dev.somnium.boss.watchmaker.LateHour::new, 1.6F, 3.8F);
        SANDMAN = entity(registrar, "sandman", EntityType.Builder.of(dev.somnium.boss.sandman.Sandman::new, MobCategory.MONSTER).sized(1.1F, 3.5F).eyeHeight(3).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10).updateInterval(1));
        registrar.attributes(SANDMAN, dev.somnium.boss.sandman.Sandman.createAttributes());
        SAND_SHEEP = prop(registrar, "sand_sheep", dev.somnium.boss.sandman.SandSheep::new, 1.4F, 1.3F);
        WEAVER_BELL = prop(registrar, "weaver_bell", (type, level) -> new BorrowedPiece(type, level, BorrowedPiece.Kind.BELL), 1.8F, 2.6F);
        WEAVER_GEAR = prop(registrar, "weaver_gear", (type, level) -> new BorrowedPiece(type, level, BorrowedPiece.Kind.GEAR), 1.8F, 2.8F);
        WEAVER_TIDE = prop(registrar, "weaver_tide", (type, level) -> new BorrowedPiece(type, level, BorrowedPiece.Kind.TIDE), 3, 0.5F);
        SAND_WAVE = prop(registrar, "sand_wave", dev.somnium.boss.sandman.SandWave::new, 3, 0.5F);
        WHIRLPOOL = prop(registrar, "whirlpool", dev.somnium.boss.sandman.Whirlpool::new, 3, 0.5F);
        WAKER_PART = prop(registrar, "waker_part", WakerPart::new, 1, 1);
        CLOCK_HAND = prop(registrar, "clock_hand", ClockHand::new, 1, 1);
        WAKER_BIRD = prop(registrar, "waker_bird", WakerBird::new, 0.7F, 0.7F);
        ROLLING_GEAR = prop(registrar, "rolling_gear", RollingGear::new, 1.3F, 1.5F);
        TOWER_GEAR = entity(registrar, "tower_gear", EntityType.Builder.<dev.somnium.entity.TowerGear>of(dev.somnium.entity.TowerGear::new, MobCategory.MISC).noLootTable().sized(1, 1).fireImmune().clientTrackingRange(8).updateInterval(Integer.MAX_VALUE));
        TOWER_PENDULUM = entity(registrar, "tower_pendulum", EntityType.Builder.<TowerPendulum>of(TowerPendulum::new, MobCategory.MISC).noLootTable().sized(1, 1).fireImmune().clientTrackingRange(8).updateInterval(Integer.MAX_VALUE));
        var step = Somnium.id("entity.paralysis_sentinel.step");
        SENTINEL_STEP = registrar.register(BuiltInRegistries.SOUND_EVENT, step, () -> SoundEvent.createVariableRangeEvent(step));

        MIST_RAM = entity(registrar, "mist_ram", EntityType.Builder.of(MistRam::new, MobCategory.CREATURE).sized(0.9F, 1.3F).eyeHeight(1.2F).passengerAttachments(1.2F).clientTrackingRange(10));
        registrar.attributes(MIST_RAM, MistRam.createAttributes());
        registrar.spawnPlacement(MIST_RAM, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules);
        spawnEgg(registrar, "mist_ram", MIST_RAM);

        CLOUD_ALLAY = entity(registrar, "cloud_allay", EntityType.Builder.of(CloudAllay::new, MobCategory.AMBIENT).sized(0.6F, 0.9F).eyeHeight(0.65F).clientTrackingRange(8));
        registrar.attributes(CLOUD_ALLAY, CloudAllay.createAttributes());
        registrar.spawnPlacement(CLOUD_ALLAY, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Mob::checkMobSpawnRules);
        spawnEgg(registrar, "cloud_allay", CLOUD_ALLAY);

        PATCHED_BEAR = entity(registrar, "patched_bear", EntityType.Builder.of(dev.somnium.entity.PatchedBear::new, MobCategory.MISC).noLootTable().sized(0.5F, 0.9F).eyeHeight(0.7F).fireImmune().clientTrackingRange(8));
        registrar.attributes(PATCHED_BEAR, dev.somnium.entity.PatchedBear.createAttributes());
        spawnEgg(registrar, "patched_bear", PATCHED_BEAR);

        PILLOW_OWL = entity(registrar, "pillow_owl", EntityType.Builder.of(dev.somnium.entity.PillowOwl::new, MobCategory.AMBIENT).sized(0.65F, 0.7F).eyeHeight(0.5F).clientTrackingRange(8));
        registrar.attributes(PILLOW_OWL, dev.somnium.entity.PillowOwl.createAttributes());
        registrar.spawnPlacement(PILLOW_OWL, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, dev.somnium.entity.PillowOwl::canSpawn);
        spawnEgg(registrar, "pillow_owl", PILLOW_OWL);
        MEMORY_FIREFLY = entity(registrar, "memory_firefly", EntityType.Builder.of(MemoryFirefly::new, MobCategory.AMBIENT).sized(1, 1).eyeHeight(0.5F).fireImmune().clientTrackingRange(6));
        registrar.attributes(MEMORY_FIREFLY, MemoryFirefly.createAttributes());
        registrar.spawnPlacement(MEMORY_FIREFLY, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Mob::checkMobSpawnRules);
        spawnEgg(registrar, "memory_firefly", MEMORY_FIREFLY);

        UPDRAFT = entity(registrar, "updraft", EntityType.Builder.<Updraft>of(Updraft::new, MobCategory.MISC).sized((float) Updraft.RADIUS * 2, (float) Updraft.HEIGHT).fireImmune().clientTrackingRange(10).updateInterval(20));
        SLEEPING_STATUE = entity(registrar, "sleeping_statue", EntityType.Builder.<dev.somnium.entity.SleepingStatue>of(dev.somnium.entity.SleepingStatue::new, MobCategory.MISC).noLootTable().noSummon().sized(1, 1.2F).fireImmune().clientTrackingRange(6).updateInterval(20));
        WINDMILL_SAILS = entity(registrar, "windmill_sails", EntityType.Builder.<WindmillSails>of(WindmillSails::new, MobCategory.MISC).noLootTable().sized(1, 1).fireImmune().clientTrackingRange(10).updateInterval(Integer.MAX_VALUE));
    }

    /** Uma peça da luta com o Despertador. */
    private static <T extends Entity> EntityType<T> prop(Registrar registrar, String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return entity(registrar, name, EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(6).updateInterval(1));
    }

    private static <T extends Entity> EntityType<T> entity(Registrar registrar, String name, EntityType.Builder<T> builder) {
        var id = Somnium.id(name);
        return registrar.register(BuiltInRegistries.ENTITY_TYPE, id, () -> builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    /** Hostil do mod: some no Pacífico e só nasce no escuro. */
    private static <T extends Monster> EntityType<T> monster(Registrar registrar, String name, EntityType.Builder<T> builder, AttributeSupplier.Builder attributes) {
        return monster(registrar, name, builder, attributes, Monster::checkMonsterSpawnRules);
    }

    private static <T extends Monster> EntityType<T> monster(Registrar registrar, String name, EntityType.Builder<T> builder, AttributeSupplier.Builder attributes, SpawnPlacements.SpawnPredicate<T> rules) {
        return hostile(registrar, name, builder.notInPeaceful(), attributes, rules);
    }

    private static <T extends Monster> EntityType<T> hostile(Registrar registrar, String name, EntityType.Builder<T> builder, AttributeSupplier.Builder attributes, SpawnPlacements.SpawnPredicate<T> rules) {
        EntityType<T> type = entity(registrar, name, builder);
        registrar.attributes(type, attributes);
        registrar.spawnPlacement(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rules);
        spawnEgg(registrar, name, type);
        return type;
    }

    private static void spawnEgg(Registrar registrar, String name, EntityType<? extends Mob> type) {
        var id = Somnium.id(name + "_spawn_egg");
        registrar.register(BuiltInRegistries.ITEM, id, () -> new SpawnEggItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG)));
    }
}
