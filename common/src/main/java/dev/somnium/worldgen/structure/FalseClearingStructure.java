package dev.somnium.worldgen.structure;

import java.util.Arrays;
import java.util.List;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A Clareira falsa: o gramado, com o arco e as quatro árvores, e os quartos enterrados sob ele. As medidas são as de {@code docs/ferramentas/falso.py}. */
public class FalseClearingStructure extends ManorStructure {
    public static final MapCodec<FalseClearingStructure> CLEARING_CODEC = simpleCodec(FalseClearingStructure::new);
    /** Do gramado até a camada de baixo de cada modelo. */
    private static final int ROOMS = 15, LAWN = 1;

    public FalseClearingStructure(StructureSettings settings) { super(settings); }

    @Override
    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return clearing(templates, center, door); }

    /** A Clareira de verdade é aberta: aqui nada em volta pode ficar mais alto que o gramado. */
    @Override
    protected int floor(int[] heights, int[] edge) { return Arrays.stream(heights).max().orElseThrow() + 3; } // entre uma medida e outra ainda cabe um morro

    /** Sem casa em cima, cabe no alto dos morros. */
    @Override
    protected int highest() { return 210; }

    public static List<StructurePiece> clearing(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.CLEARING),
            new IslandTemplatePiece(templates, Somnium.id("false_clearing/rooms"), center.below(ROOMS), door, false),
            new IslandTemplatePiece(templates, Somnium.id("false_clearing/lawn"), center.below(LAWN), door, false));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.FALSE_CLEARING; }
}
