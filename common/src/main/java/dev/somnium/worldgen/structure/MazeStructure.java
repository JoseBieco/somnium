package dev.somnium.worldgen.structure;

import java.util.Optional;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** O Labirinto de Lavanda: cada um tem o seu desenho. */
public class MazeStructure extends Structure {
    public static final MapCodec<MazeStructure> CODEC = simpleCodec(MazeStructure::new);
    private static final int MAX_DROP = 6;

    public MazeStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return IslandSite.find(context, MazeLayout.SIZE, MAX_DROP)
            .map(site -> new GenerationStub(site.floor(), builder -> builder.addPiece(new MazePiece(site.floor(), context.random().nextLong(), site.door()))));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.MAZE; }
}
