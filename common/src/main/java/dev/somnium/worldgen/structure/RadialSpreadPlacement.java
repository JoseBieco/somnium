package dev.somnium.worldgen.structure;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/** {@code random_spread} só entre duas distâncias do centro e longe de vários outros conjuntos; o do jogo só evita um. É subclasse porque {@code /locate} e os mapas só conhecem os tipos do jogo. */
public class RadialSpreadPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<RadialSpreadPlacement> CODEC = RecordCodecBuilder.<RadialSpreadPlacement>mapCodec(i -> placementCodec(i).and(i.group(
        Codec.intRange(1, 4096).fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
        Codec.intRange(0, 4096).fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
        Codec.intRange(0, 1_000_000).optionalFieldOf("min_radius", 0).forGetter(p -> p.minRadius),
        Codec.intRange(0, 1_000_000).optionalFieldOf("max_radius", 1_000_000).forGetter(p -> p.maxRadius),
        ExclusionZone.CODEC.listOf().optionalFieldOf("avoid", List.of()).forGetter(p -> p.avoid)
    )).apply(i, RadialSpreadPlacement::new)).validate(p -> p.spacing() > p.separation() && p.maxRadius > p.minRadius
        ? DataResult.success(p) : DataResult.error(() -> "spacing deve passar de separation, e max_radius de min_radius"));

    private final int minRadius, maxRadius;
    private final List<ExclusionZone> avoid;

    public RadialSpreadPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusion,
            int spacing, int separation, int minRadius, int maxRadius, List<ExclusionZone> avoid) {
        super(locateOffset, method, frequency, salt, exclusion, spacing, separation, RandomSpreadType.LINEAR);
        this.minRadius = minRadius;
        this.maxRadius = maxRadius;
        this.avoid = avoid;
    }

    /** O limite fica aqui, e não em {@code isPlacementChunk}: a busca do jogo só consulta este. */
    @Override
    public boolean applyAdditionalChunkRestrictions(int chunkX, int chunkZ, long seed) {
        double x = chunkX * 16.0 + 8, z = chunkZ * 16.0 + 8, distance = x * x + z * z;
        return distance >= (double) minRadius * minRadius && distance <= (double) maxRadius * maxRadius && super.applyAdditionalChunkRestrictions(chunkX, chunkZ, seed);
    }

    @Override
    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return super.applyInteractionsWithOtherStructures(state, chunkX, chunkZ)
            && avoid.stream().noneMatch(zone -> state.hasStructureChunkInRange(zone.otherSet(), chunkX, chunkZ, zone.chunkCount()));
    }

    /** O jogo prende o tipo de retorno à classe-mãe, mas só usa este codec para gravar um objeto desta classe. */
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<RandomSpreadStructurePlacement> codec() { return (MapCodec) CODEC; }
}
