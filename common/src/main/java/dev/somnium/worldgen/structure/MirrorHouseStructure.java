package dev.somnium.worldgen.structure;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A Casa do Lago nasce na divisa do Sonho com o Pesadelo, com o lago dela. O centro é o meio do lago, na altura da margem. */
public class MirrorHouseStructure extends ManorStructure {
    public static final MapCodec<MirrorHouseStructure> HOUSE_CODEC = simpleCodec(MirrorHouseStructure::new);
    /** As medidas de {@code docs/ferramentas/casa_do_lago.py}: a margem sobre o espelho, o que a casa de baixo desce e quanto o lago fica à frente da casa. */
    private static final int SHORE = 2, TOP = 30, LAKE_Z = 3;
    /** Até onde se procura o outro lado da divisa. */
    private static final int BORDER = 96;

    public MirrorHouseStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) { return super.findGenerationPoint(context).filter(stub -> border(context, stub.position())); }

    private static boolean border(GenerationContext context, BlockPos at) {
        boolean dream = false, nightmare = false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            boolean dark = context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(at.getX() + dx * BORDER), QuartPos.fromBlock(100), QuartPos.fromBlock(at.getZ() + dz * BORDER)).is(Somnium.NIGHTMARE);
            nightmare |= dark;
            dream |= !dark;
        }
        return dream && nightmare;
    }

    @Override
    protected List<StructurePiece> build(StructureTemplateManager templates, BlockPos center, Rotation door) { return house(templates, center, door); }

    public static List<StructurePiece> house(StructureTemplateManager templates, BlockPos center, Rotation door) {
        return List.of(new ManorIslandPiece(center, door, ManorIslandPiece.Shape.LAKE), new IslandTemplatePiece(templates, Somnium.id("mirror_house"), center.below(SHORE + TOP), door, false));
    }

    /** Um ponto da casa: x e z a partir do meio dela, y do espelho do lago. */
    public static BlockPos at(BlockPos center, Rotation door, int x, int y, int z) { return center.offset(new BlockPos(x, y - SHORE, z - LAKE_Z).rotate(door)); }

    @Override
    public StructureType<?> type() { return SomniumStructures.MIRROR_HOUSE; }
}
