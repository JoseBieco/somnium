package dev.somnium.worldgen.structure;

import java.util.List;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A Torre da Alvorada escolhe o lugar como o Casarão, e também traz a própria ilha. */
public class DawnTowerStructure extends ManorStructure {
    public static final MapCodec<DawnTowerStructure> TOWER_CODEC = simpleCodec(DawnTowerStructure::new);
    /** Onde começa cada modelo, a partir do piso do térreo; as medidas são as de {@code docs/ferramentas/torre.py}. */
    private static final int MIDDLE = 14, UPPER = 38;

    public DawnTowerStructure(StructureSettings settings) { super(settings); }

    @Override
    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return tower(templates, center, door); }

    public static List<StructurePiece> tower(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.TOWER),
            new IslandTemplatePiece(templates, Somnium.id("dawn_tower/lower"), center, door, false),
            new IslandTemplatePiece(templates, Somnium.id("dawn_tower/middle"), center.above(MIDDLE), door, false),
            new IslandTemplatePiece(templates, Somnium.id("dawn_tower/upper"), center.above(UPPER), door, false));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.DAWN_TOWER; }
}
