package dev.somnium.worldgen.structure;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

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
    private static final int UPPER = 14, GARDEN = 34, STEP = 20, NEAR = 12, NO_LAND = 96, LOWEST = 80, HIGHEST = 150;

    public ManorStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Uma grade só para os nove lugares: cada altura custa uma coluna inteira de ruído.
        Integer[][] grid = new Integer[7][7];
        Site best = null;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            int x = context.chunkPos().getMiddleBlockX() + (i - 1) * STEP, z = context.chunkPos().getMiddleBlockZ() + (j - 1) * STEP;
            if (!IslandSite.allowed(context, x, z, 5 * STEP)) continue;
            int[] heights = new int[25];
            for (int cell = 0; cell < 25; cell++) {
                int column = i + cell % 5, row = j + cell / 5;
                if (grid[column][row] == null) grid[column][row] = IslandSite.top(context, context.chunkPos().getMiddleBlockX() + (column - 3) * STEP, context.chunkPos().getMiddleBlockZ() + (row - 3) * STEP);
                heights[cell] = grid[column][row];
            }
            Site site = site(x, z, heights);
            if (best == null || site.score > best.score) best = site;
        }
        if (best == null) return Optional.empty();
        Site site = best;
        return Optional.of(new GenerationStub(site.center, builder -> build(context.structureTemplateManager(), site.center, site.door).forEach(builder::addPiece)));
    }

    /** O piso fica perto do alto do relevo da borda: mais baixo, a casa nasceria num poço. */
    private Site site(int x, int z, int[] heights) {
        int[] edge = IntStream.range(0, 25).filter(cell -> cell % 5 % 4 == 0 || cell / 5 % 4 == 0).map(cell -> heights[cell]).toArray(), land = Arrays.stream(edge).filter(y -> y > IslandSite.LOWEST_LAND).sorted().toArray();
        int floor = land.length == 0 ? NO_LAND : Math.clamp(floor(heights, land), LOWEST, highest()), score = 0;
        for (int y : edge) score += Math.abs(y - floor) <= NEAR ? 1 : y > floor ? -2 : 0;
        return new Site(new BlockPos(x, floor, z), IslandSite.door(heights, floor), score);
    }

    /** {@code edge} são as alturas da borda, em ordem. */
    protected int floor(int[] heights, int[] edge) { return edge[(edge.length - 1) * 7 / 10]; }

    protected int highest() { return HIGHEST; }

    private record Site(BlockPos center, Rotation door, int score) {}

    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return pieces(templates, center, door); }

    /** A ilha vem primeiro: ela limpa o espaço que os modelos ocupam. */
    public static List<StructurePiece> pieces(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.MANOR),
            new IslandTemplatePiece(templates, Somnium.id("manor/lower"), center, door, false),
            new IslandTemplatePiece(templates, Somnium.id("manor/upper"), center.above(UPPER), door, false),
            new IslandTemplatePiece(templates, Somnium.id("manor/garden"), center.offset(new BlockPos(0, 0, GARDEN).rotate(door)), door, false));
    }

    /** Um ponto da casa, nas medidas de {@code docs/ferramentas/casarao.py}. O jardim começa em z 48. */
    public static BlockPos at(BlockPos center, Rotation door, int x, int y, int z) { return center.offset(new BlockPos(x - HALF, y, z - HALF).rotate(door)); }

    @Override
    public StructureType<?> type() { return SomniumStructures.MANOR; }
}
