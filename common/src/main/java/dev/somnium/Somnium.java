package dev.somnium;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.somnium.boss.WeaverSounds;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.worldgen.CloudRimFeature;
import dev.somnium.worldgen.DreamTreeFeature;
import dev.somnium.worldgen.GiantGearFeature;
import dev.somnium.worldgen.MistBandFeature;
import dev.somnium.worldgen.ParalysisTreeFeature;
import dev.somnium.worldgen.RadialZoneFunction;
import dev.somnium.worldgen.ShallowPondFeature;
import dev.somnium.worldgen.structure.SomniumStructures;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class Somnium {
    public static final String MOD_ID = "somnium_insomnia_plane";
    public static final Logger LOG = LoggerFactory.getLogger("Somnium");
    public static final ResourceKey<Level> INSOMNIA_PLANE = ResourceKey.create(Registries.DIMENSION, id("insomnia_plane"));
    public static final TagKey<Biome> NIGHTMARE = TagKey.create(Registries.BIOME, id("nightmare")), DREAM = TagKey.create(Registries.BIOME, id("dream"));

    private Somnium() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init(Registrar registrar) {
        SomniumBlocks.register(registrar);
        SomniumEntities.register(registrar);
        WeaverSounds.register(registrar);
        SomniumSounds.register(registrar);
        SomniumEffects.register(registrar);
        SomniumItems.register(registrar);
        dev.somnium.journal.Journal.register(registrar);
        SomniumTriggers.register(registrar);
        registrar.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, id("radial_zone"), () -> RadialZoneFunction.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("shallow_pond"), () -> ShallowPondFeature.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("cloud_rim"), () -> CloudRimFeature.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("mist_band"), () -> MistBandFeature.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("giant_gear"), () -> GiantGearFeature.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("dream_tree"), () -> DreamTreeFeature.CODEC);
        registrar.register(BuiltInRegistries.FEATURE_TYPE, id("paralysis_tree"), () -> ParalysisTreeFeature.CODEC);
        SomniumStructures.register(registrar);
    }
}
