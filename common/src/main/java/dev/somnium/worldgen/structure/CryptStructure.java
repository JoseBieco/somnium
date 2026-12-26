package dev.somnium.worldgen.structure;

import net.minecraft.world.level.block.Rotation;
import net.minecraft.resources.Identifier;
import dev.somnium.Somnium;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A Cripta da Paralisia: um labirinto de um andar, enterrado até o teto. */
public class CryptStructure extends Structure {
    public static final MapCodec<CryptStructure> CODEC = simpleCodec(CryptStructure::new);
    private static final Identifier FACE = Somnium.id("crypt_face");
    private static final int MAX_DROP = 6;

    public CryptStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return IslandSite.find(context, CryptLayout.SIZE, MAX_DROP)
            .map(site -> new GenerationStub(site.floor(), builder -> {
                builder.addPiece(new CryptPiece(site.floor(), context.random().nextLong()));
                // Peça à parte: uma Cripta gravada antes do Rosto só tem a primeira, e termina como começou.
                builder.addPiece(new IslandTemplatePiece(context.structureTemplateManager(), FACE, site.floor().offset(0, CryptPiece.ROOF + 1, 1), Rotation.NONE, false));
            }));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.CRYPT; }
}
