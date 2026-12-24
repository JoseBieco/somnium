package dev.somnium.worldgen.structure;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** O chão do Casarão: aterra e limpa o terreno da casa e do jardim, e desce em rampa até o relevo em volta. */
public class ManorIslandPiece extends StructurePiece {
    /** O meio da ilha fica entre a casa e o jardim, {@code SHIFT} blocos à frente do centro da casa. */
    private static final int SHIFT = 10, WIDE = 29, LONG = 40, RAMP = 12, CLEAR = 64, DEEPEST = 32;

    private final BlockPos center;
    private final Rotation door;

    public ManorIslandPiece(BlockPos center, Rotation door) {
        super(SomniumStructures.MANOR_ISLAND_PIECE, 0, box(center, door));
        this.center = center;
        this.door = door;
    }

    public ManorIslandPiece(CompoundTag tag) {
        super(SomniumStructures.MANOR_ISLAND_PIECE, tag);
        center = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0));
        door = Rotation.values()[tag.getIntOr("Turn", 0)];
    }

    private static BoundingBox box(BlockPos center, Rotation door) {
        BlockPos reach = new BlockPos(WIDE + RAMP, 0, LONG + RAMP);
        return BoundingBox.fromCorners(center.offset(new BlockPos(-reach.getX(), -DEEPEST, SHIFT - reach.getZ()).rotate(door)), center.offset(new BlockPos(reach.getX(), CLEAR, SHIFT + reach.getZ()).rotate(door)));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", center.getX());
        tag.putInt("Y", center.getY());
        tag.putInt("Z", center.getZ());
        tag.putInt("Turn", door.ordinal());
    }

    /** O bloco do piso do térreo no meio da casa. */
    public BlockPos center() { return center; }

    public Rotation door() { return door; }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        var pos = new BlockPos.MutableBlockPos();
        BlockPos middle = center.offset(new BlockPos(0, 0, SHIFT).rotate(door));
        boolean turned = door == Rotation.CLOCKWISE_90 || door == Rotation.COUNTERCLOCKWISE_90;
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX()); x <= Math.min(boundingBox.maxX(), chunkBox.maxX()); x++)
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ()); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ()); z++) {
                double across = (turned ? z - middle.getZ() : x - middle.getX()) / (double) WIDE, along = (turned ? x - middle.getX() : z - middle.getZ()) / (double) LONG;
                double edge = Math.pow(Math.pow(across, 4) + Math.pow(along, 4), 0.25);
                // Além da borda, um degrau por bloco.
                int slope = edge <= 1 ? 0 : (int) Math.ceil((edge - 1) * WIDE);
                if (slope > RAMP) continue;
                for (int y = slope + 1; y <= CLEAR; y++) if (!level.getBlockState(pos.set(x, center.getY() + y, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                int depth = slope == 0 ? Math.min(DEEPEST, 3 + (int) (22 * (1 - edge * edge) + noise(x >> 1, z >> 1) * 5)) : ground(level, pos, x, z, slope);
                for (int y = slope; y <= depth; y++)
                    if (IslandTemplatePiece.soft(level.getBlockState(pos.set(x, center.getY() - y, z)))) level.setBlock(pos, SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
            }
    }

    /** Até onde a rampa desce para encontrar o relevo. Sobre o vazio não há rampa: devolve menos que {@code slope}. */
    private int ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int slope) {
        for (int y = slope; y <= slope + RAMP; y++) if (!IslandTemplatePiece.soft(level.getBlockState(pos.set(x, center.getY() - y, z)))) return y;
        return -1;
    }

    private double noise(int x, int z) { return (Mth.getSeed(x, center.getY(), z) >>> 16 & 0xFFFF) / 65536.0; }
}
