package dev.somnium.worldgen.structure;

import java.util.List;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A Catedral Parada escolhe o lugar como o Casarão, e também traz a própria ilha. */
public class CathedralStructure extends ManorStructure {
    public static final MapCodec<CathedralStructure> CATHEDRAL_CODEC = simpleCodec(CathedralStructure::new);
    /** Quanto o modelo desce abaixo do piso da nave, com a cripta; a medida é a de {@code docs/ferramentas/catedral.py}. */
    private static final int DEEP = 8;

    public CathedralStructure(StructureSettings settings) { super(settings); }

    @Override
    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return cathedral(templates, center, door); }

    public static List<StructurePiece> cathedral(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.CATHEDRAL), new IslandTemplatePiece(templates, Somnium.id("still_cathedral"), center.below(DEEP), door, false));
    }

    /** Um ponto da catedral: x e z a partir do meio da ilha, y do piso da nave. */
    public static BlockPos at(BlockPos center, Rotation door, int x, int y, int z) { return center.offset(new BlockPos(x, y, z).rotate(door)); }

    @Override
    public StructureType<?> type() { return SomniumStructures.STILL_CATHEDRAL; }
}
