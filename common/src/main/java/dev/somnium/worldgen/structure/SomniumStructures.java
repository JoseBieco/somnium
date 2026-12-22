package dev.somnium.worldgen.structure;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class SomniumStructures {
    public static final StructureType<IslandTemplateStructure> ISLAND_TEMPLATE = () -> IslandTemplateStructure.CODEC;
    public static final StructurePieceType ISLAND_TEMPLATE_PIECE = (StructurePieceType.StructureTemplateType) IslandTemplatePiece::new;

    private SomniumStructures() {}

    public static void register(Registrar registrar) {
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("island_template"), () -> ISLAND_TEMPLATE);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("island_template"), () -> ISLAND_TEMPLATE_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_PLACEMENT, Somnium.id("radial_spread"), () -> RadialSpreadPlacement.CODEC);
    }
}
