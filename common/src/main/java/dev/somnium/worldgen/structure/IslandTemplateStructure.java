package dev.somnium.worldgen.structure;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/**
 * Modelos {@code .nbt} empilhados sobre uma ilha ou, com {@code free_below}, pendurados embaixo dela.
 * Cada camada sorteia um dos seus modelos. No chão a pilha sobe; pendurada, desce.
 */
public class IslandTemplateStructure extends Structure {
    public static final MapCodec<IslandTemplateStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),
        ExtraCodecs.nonEmptyList(ExtraCodecs.nonEmptyList(Identifier.CODEC.listOf()).listOf()).fieldOf("layers").forGetter(s -> s.layers),
        Codec.intRange(1, 63).fieldOf("footprint").forGetter(s -> s.footprint),
        Codec.intRange(0, 32).optionalFieldOf("sink", 1).forGetter(s -> s.sink),
        Codec.intRange(0, 128).optionalFieldOf("free_below", 0).forGetter(s -> s.freeBelow)
    ).apply(i, IslandTemplateStructure::new));
    private static final int MAX_DROP = 6;

    private final List<List<Identifier>> layers;
    private final int footprint, sink, freeBelow;

    public IslandTemplateStructure(StructureSettings settings, List<List<Identifier>> layers, int footprint, int sink, int freeBelow) {
        super(settings);
        this.layers = layers;
        this.footprint = footprint;
        this.sink = sink;
        this.freeBelow = freeBelow;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (freeBelow > 0) return IslandSite.findHanging(context, footprint, freeBelow).map(site -> new GenerationStub(site.surface(), builder -> hang(context, builder, site)));
        return IslandSite.find(context, footprint, MAX_DROP).map(site -> new GenerationStub(site.floor(), builder -> stand(context, builder, site)));
    }

    /** {@code sink} é quantas camadas do modelo ficam do piso para baixo, contando o piso. */
    private void stand(GenerationContext context, StructurePiecesBuilder builder, IslandSite.Ground site) {
        BlockPos base = site.floor().above(1 - sink);
        for (int i = 0; i < layers.size(); i++) {
            var piece = new IslandTemplatePiece(context.structureTemplateManager(), pick(context, i), base, site.door(), i == 0);
            builder.addPiece(piece);
            base = base.above(piece.template().getSize().getY());
        }
    }

    private void hang(GenerationContext context, StructurePiecesBuilder builder, IslandSite.Hanging site) {
        BlockPos top = site.surface().atY(site.underside() + 1);
        Rotation rotation = Rotation.getRandom(context.random());
        for (int i = 0; i < layers.size(); i++) {
            Identifier model = pick(context, i);
            top = top.below(context.structureTemplateManager().getOrEmpty(model).getSize().getY());
            builder.addPiece(new IslandTemplatePiece(context.structureTemplateManager(), model, top, rotation, false));
        }
        builder.addPiece(new WellPiece(site.surface(), site.underside(), rotation));
    }

    private Identifier pick(GenerationContext context, int layer) {
        var options = layers.get(layer);
        return options.get(context.random().nextInt(options.size()));
    }

    @Override
    public StructureType<?> type() { return SomniumStructures.ISLAND_TEMPLATE; }
}
