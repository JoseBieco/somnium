package dev.somnium.worldgen.structure;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** O Mostrador Partido traz a própria ilha: nasce sempre na mesma altura, haja chão ou não. */
public class DialStructure extends Structure {
    public static final MapCodec<DialStructure> CODEC = simpleCodec(DialStructure::new);
    public static final int FLOOR = 100;

    public DialStructure(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos center = new BlockPos(context.chunkPos().getMiddleBlockX(), FLOOR, context.chunkPos().getMiddleBlockZ());
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new DialPiece(center, context.random().nextInt()))));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.DIAL; }
}
