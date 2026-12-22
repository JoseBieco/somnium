package dev.somnium.registry;

import dev.somnium.Somnium;
import dev.somnium.entity.CloudAllay;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.entity.MistRam;
import dev.somnium.entity.RisingBlockEntity;
import dev.somnium.entity.Updraft;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public final class SomniumEntities {
    public static EntityType<MistRam> MIST_RAM;
    public static EntityType<CloudAllay> CLOUD_ALLAY;
    public static EntityType<MemoryFirefly> MEMORY_FIREFLY;
    public static EntityType<Updraft> UPDRAFT;
    public static EntityType<RisingBlockEntity> RISING_BLOCK;

    private SomniumEntities() {}

    public static void register(Registrar registrar) {
        RISING_BLOCK = entity(registrar, "rising_block", EntityType.Builder.<RisingBlockEntity>of(RisingBlockEntity::new, MobCategory.MISC).noLootTable().sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20));

        MIST_RAM = entity(registrar, "mist_ram", EntityType.Builder.of(MistRam::new, MobCategory.CREATURE).sized(0.9F, 1.3F).eyeHeight(1.2F).clientTrackingRange(10));
        registrar.attributes(MIST_RAM, MistRam.createAttributes());
        registrar.spawnPlacement(MIST_RAM, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules);
        spawnEgg(registrar, "mist_ram", MIST_RAM);

        CLOUD_ALLAY = entity(registrar, "cloud_allay", EntityType.Builder.of(CloudAllay::new, MobCategory.AMBIENT).sized(0.6F, 0.9F).eyeHeight(0.65F).clientTrackingRange(8));
        registrar.attributes(CLOUD_ALLAY, CloudAllay.createAttributes());
        registrar.spawnPlacement(CLOUD_ALLAY, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Mob::checkMobSpawnRules);
        spawnEgg(registrar, "cloud_allay", CLOUD_ALLAY);

        MEMORY_FIREFLY = entity(registrar, "memory_firefly", EntityType.Builder.of(MemoryFirefly::new, MobCategory.AMBIENT).sized(1, 1).eyeHeight(0.5F).fireImmune().clientTrackingRange(6));
        registrar.attributes(MEMORY_FIREFLY, MemoryFirefly.createAttributes());
        registrar.spawnPlacement(MEMORY_FIREFLY, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Mob::checkMobSpawnRules);
        spawnEgg(registrar, "memory_firefly", MEMORY_FIREFLY);

        UPDRAFT = entity(registrar, "updraft", EntityType.Builder.<Updraft>of(Updraft::new, MobCategory.MISC).sized((float) Updraft.RADIUS * 2, (float) Updraft.HEIGHT).fireImmune().clientTrackingRange(10).updateInterval(20));
    }

    private static <T extends Entity> EntityType<T> entity(Registrar registrar, String name, EntityType.Builder<T> builder) {
        var id = Somnium.id(name);
        return registrar.register(BuiltInRegistries.ENTITY_TYPE, id, () -> builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    private static void spawnEgg(Registrar registrar, String name, EntityType<? extends Mob> type) {
        var id = Somnium.id(name + "_spawn_egg");
        registrar.register(BuiltInRegistries.ITEM, id, () -> new SpawnEggItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG)));
    }
}
