package dev.somnium.worldgen.structure;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Um modelo girado em torno do próprio centro. O de baixo ganha fundação até o relevo. */
public class IslandTemplatePiece extends TemplateStructurePiece {
    private static final int DEEPEST_FOUNDATION = 12;
    private final boolean foundation;

    /** {@code center} é o centro da camada de baixo do modelo. */
    public IslandTemplatePiece(StructureTemplateManager templates, Identifier model, BlockPos center, Rotation rotation, boolean foundation) {
        super(SomniumStructures.ISLAND_TEMPLATE_PIECE, 0, templates, model, model.toString(), settings(templates, model, rotation), center.subtract(pivot(templates, model)));
        this.foundation = foundation;
    }

    public IslandTemplatePiece(StructureTemplateManager templates, CompoundTag tag) {
        super(SomniumStructures.ISLAND_TEMPLATE_PIECE, tag, templates, model -> settings(templates, model, Rotation.values()[tag.getIntOr("Turn", 0)]));
        foundation = tag.getBooleanOr("Foundation", false);
    }

    private static BlockPos pivot(StructureTemplateManager templates, Identifier model) {
        var size = templates.getOrEmpty(model).getSize();
        return new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
    }

    /** A forma de cercas e escadas já vem pronta no modelo: ajustar pelos vizinhos quebraria na divisa de chunks. */
    private static StructurePlaceSettings settings(StructureTemplateManager templates, Identifier model, Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot(templates, model)).setKnownShape(true).setFinalizeEntities(true);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt("Turn", placeSettings.getRotation().ordinal());
        tag.putBoolean("Foundation", foundation);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        super.postProcess(level, structures, generator, random, chunkBox, chunk, reference);
        if (foundation) support(level, boundingBox, chunkBox);
    }

    /** Leva cada coluna do piso até a terra. Sobre o vazio, deixa só uma beirada irregular, como a barriga de uma ilha. */
    static void support(WorldGenLevel level, BoundingBox box, BoundingBox chunkBox) {
        for (int x = Math.max(box.minX(), chunkBox.minX()); x <= Math.min(box.maxX(), chunkBox.maxX()); x++)
            for (int z = Math.max(box.minZ(), chunkBox.minZ()); z <= Math.min(box.maxZ(), chunkBox.maxZ()); z++) {
                BlockPos floor = new BlockPos(x, box.minY(), z);
                // Um poste de tronco também é piso; só abaixo dele tronco conta como árvore.
                BlockState laid = level.getBlockState(floor);
                if (soft(laid) && !laid.is(BlockTags.LOGS)) continue;
                int depth = 1;
                while (depth <= DEEPEST_FOUNDATION && soft(level.getBlockState(floor.below(depth)))) depth++;
                if (depth > DEEPEST_FOUNDATION) depth = 3 + Math.floorMod(x * 31 + z * 17, 3);
                BlockState fill = (level.getBiome(floor).is(Somnium.NIGHTMARE) ? SomniumBlocks.INSOMNIA_STONE : SomniumBlocks.DREAM_STONE).defaultBlockState();
                for (int d = 1; d < depth; d++) level.setBlock(floor.below(d), fill, 2);
            }
    }

    static boolean soft(BlockState state) {
        return state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
            || !state.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP);
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox chunkBox) {}
}
