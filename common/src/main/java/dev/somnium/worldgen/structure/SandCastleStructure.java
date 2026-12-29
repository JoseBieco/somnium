package dev.somnium.worldgen.structure;

import java.util.List;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** O Castelo de Areia escolhe o lugar como o Casarão, e também traz a própria ilha. */
public class SandCastleStructure extends ManorStructure {
    public static final MapCodec<SandCastleStructure> CASTLE_CODEC = simpleCodec(SandCastleStructure::new);
    /** O meio da ilha fica a isto do meio do pátio, para o lado da concha; as medidas são as de {@code docs/ferramentas/castelo.py}. */
    private static final int BACK = 4;

    public SandCastleStructure(StructureSettings settings) { super(settings); }

    @Override
    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return castle(templates, center, door); }

    public static List<StructurePiece> castle(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.CASTLE), new IslandTemplatePiece(templates, Somnium.id("sand_castle"), center, door, false));
    }

    /** Um ponto do castelo: x e z a partir do meio do pátio, y do piso do térreo. */
    public static BlockPos at(BlockPos center, Rotation door, int x, int y, int z) { return center.offset(new BlockPos(x, y, z + BACK).rotate(door)); }

    @Override
    public StructureType<?> type() { return SomniumStructures.SAND_CASTLE; }
}
