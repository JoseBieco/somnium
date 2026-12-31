package dev.somnium.worldgen.structure;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class SomniumStructures {
    public static final StructureType<IslandTemplateStructure> ISLAND_TEMPLATE = () -> IslandTemplateStructure.CODEC;
    public static final StructurePieceType ISLAND_TEMPLATE_PIECE = (StructurePieceType.StructureTemplateType) IslandTemplatePiece::new;
    public static final StructurePieceType WELL_PIECE = (StructurePieceType.ContextlessType) WellPiece::new;
    public static final StructureType<DialStructure> DIAL = () -> DialStructure.CODEC;
    public static final StructurePieceType DIAL_PIECE = (StructurePieceType.ContextlessType) DialPiece::new;
    public static final StructureType<CryptStructure> CRYPT = () -> CryptStructure.CODEC;
    public static final StructurePieceType CRYPT_PIECE = (StructurePieceType.ContextlessType) CryptPiece::new;
    public static final StructureType<MazeStructure> MAZE = () -> MazeStructure.CODEC;
    public static final StructurePieceType MAZE_PIECE = (StructurePieceType.ContextlessType) MazePiece::new;
    public static final StructureType<ManorStructure> MANOR = () -> ManorStructure.CODEC;
    public static final StructureType<DawnTowerStructure> DAWN_TOWER = () -> DawnTowerStructure.TOWER_CODEC;
    public static final StructureType<SandCastleStructure> SAND_CASTLE = () -> SandCastleStructure.CASTLE_CODEC;
    public static final StructureType<CathedralStructure> STILL_CATHEDRAL = () -> CathedralStructure.CATHEDRAL_CODEC;
    public static final StructureType<MirrorHouseStructure> MIRROR_HOUSE = () -> MirrorHouseStructure.HOUSE_CODEC;
    public static final StructureType<FalseClearingStructure> FALSE_CLEARING = () -> FalseClearingStructure.CLEARING_CODEC;
    public static final StructurePieceType MANOR_ISLAND_PIECE = (StructurePieceType.ContextlessType) ManorIslandPiece::new;

    private SomniumStructures() {}

    public static void register(Registrar registrar) {
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("island_template"), () -> ISLAND_TEMPLATE);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("island_template"), () -> ISLAND_TEMPLATE_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("well"), () -> WELL_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("broken_dial"), () -> DIAL);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("broken_dial"), () -> DIAL_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("paralysis_crypt"), () -> CRYPT);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("paralysis_crypt"), () -> CRYPT_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("lavender_maze"), () -> MAZE);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("lavender_maze"), () -> MAZE_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("wardrobe_manor"), () -> MANOR);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("dawn_tower"), () -> DAWN_TOWER);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("sand_castle"), () -> SAND_CASTLE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("still_cathedral"), () -> STILL_CATHEDRAL);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("mirror_house"), () -> MIRROR_HOUSE);
        registrar.register(BuiltInRegistries.STRUCTURE_TYPE, Somnium.id("false_clearing"), () -> FALSE_CLEARING);
        registrar.register(BuiltInRegistries.STRUCTURE_PIECE, Somnium.id("manor_island"), () -> MANOR_ISLAND_PIECE);
        registrar.register(BuiltInRegistries.STRUCTURE_PLACEMENT, Somnium.id("radial_spread"), () -> RadialSpreadPlacement.CODEC);
    }
}
