package dev.somnium.worldgen.structure;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** O Casarão dos Armários traz a própria ilha, na altura do chão em volta. A porta olha para o lado mais fácil de chegar. */
public class ManorStructure extends Structure {
    public static final MapCodec<ManorStructure> CODEC = simpleCodec(ManorStructure::new);
    /** Metade da planta de 48×48 da casa: o canto do modelo fica a isto do centro. */
    private static final int HALF = 24;
    private static final int UPPER = 14, GARDEN = 34, SEARCH = 80, NO_LAND = 96, LOWEST = 80, HIGHEST = 120;

    public ManorStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        int[] heights = IslandSite.heights(context, x, z, SEARCH), land = Arrays.stream(heights).filter(y -> y > IslandSite.LOWEST_LAND).sorted().toArray();
        int floor = land.length == 0 ? NO_LAND : Math.clamp(land[land.length / 2], LOWEST, HIGHEST);
        BlockPos center = new BlockPos(x, floor, z);
        return Optional.of(new GenerationStub(center, builder -> pieces(context.structureTemplateManager(), center, IslandSite.door(heights, floor)).forEach(builder::addPiece)));
    }

    /** A ilha vem primeiro: ela limpa o espaço que os modelos ocupam. */
    public static List<StructurePiece> pieces(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door),
            new IslandTemplatePiece(templates, Somnium.id("manor/lower"), center, door, false),
            new IslandTemplatePiece(templates, Somnium.id("manor/upper"), center.above(UPPER), door, false),
            new IslandTemplatePiece(templates, Somnium.id("manor/garden"), center.offset(new BlockPos(0, 0, GARDEN).rotate(door)), door, false));
    }

    /** Um ponto da casa, nas medidas de {@code docs/ferramentas/casarao.py}. O jardim começa em z 48. */
    public static BlockPos at(BlockPos center, Rotation door, int x, int y, int z) { return center.offset(new BlockPos(x - HALF, y, z - HALF).rotate(door)); }

    @Override
    public StructureType<?> type() { return SomniumStructures.MANOR; }
}
