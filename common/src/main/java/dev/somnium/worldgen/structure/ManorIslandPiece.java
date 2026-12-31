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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** O chão de um lugar com ilha própria: aterra e limpa o terreno, e desce em rampa até o relevo em volta. */
public class ManorIslandPiece extends StructurePiece {
    /** {@code shift} é quanto o meio da ilha fica à frente do centro da construção. A ordem vai para o disco. */
    public enum Shape {
        MANOR(10, 29, 40, 64), TOWER(0, 25, 25, 78), CLEARING(0, 24, 24, 48), CASTLE(0, 29, 42, 60), CATHEDRAL(0, 30, 32, 72), LAKE(0, 34, 34, 36);

        private final int shift, wide, length, clear;

        Shape(int shift, int wide, int length, int clear) {
            this.shift = shift;
            this.wide = wide;
            this.length = length;
            this.clear = clear;
        }

        private BlockState ground(int depth) {
            return (this == MANOR || this == CATHEDRAL ? SomniumBlocks.INSOMNIA_STONE : depth == 0 ? SomniumBlocks.DREAM_GRASS_BLOCK : depth < 4 ? SomniumBlocks.DREAM_DIRT : SomniumBlocks.DREAM_STONE).defaultBlockState();
        }
    }

    private static final int RAMP = 12, DEEPEST = 32;
    /** O vão da casa de baixo, dentro da borda do lago. */
    private static final int BASIN = 29, HOLLOW = 34;

    private final BlockPos center;
    private final Rotation door;
    private final Shape shape;

    public ManorIslandPiece(BlockPos center, Rotation door, Shape shape) {
        super(SomniumStructures.MANOR_ISLAND_PIECE, 0, box(center, door, shape));
        this.center = center;
        this.door = door;
        this.shape = shape;
    }

    public ManorIslandPiece(CompoundTag tag) {
        super(SomniumStructures.MANOR_ISLAND_PIECE, tag);
        center = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0));
        door = Rotation.values()[tag.getIntOr("Turn", 0)];
        shape = Shape.values()[tag.getIntOr("Shape", 0)];
    }

    private static BoundingBox box(BlockPos center, Rotation door, Shape shape) {
        BlockPos reach = new BlockPos(shape.wide + RAMP, 0, shape.length + RAMP);
        return BoundingBox.fromCorners(center.offset(new BlockPos(-reach.getX(), shape == Shape.LAKE ? -HOLLOW : -DEEPEST, shape.shift - reach.getZ()).rotate(door)), center.offset(new BlockPos(reach.getX(), shape.clear, shape.shift + reach.getZ()).rotate(door)));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", center.getX());
        tag.putInt("Y", center.getY());
        tag.putInt("Z", center.getZ());
        tag.putInt("Turn", door.ordinal());
        tag.putInt("Shape", shape.ordinal());
    }

    /** O bloco do piso do térreo no meio da construção. */
    public BlockPos center() { return center; }

    public Rotation door() { return door; }

    /** Onde o corte deixou pedra à mostra, a relva volta. */
    private void turf(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int slope) {
        for (int y = slope; y >= -slope; y--) {
            BlockState top = level.getBlockState(pos.set(x, center.getY() + y, z));
            if (IslandTemplatePiece.soft(top)) continue;
            if (top.is(SomniumBlocks.DREAM_STONE) || top.is(SomniumBlocks.DREAM_DIRT)) level.setBlock(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
            return;
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        var pos = new BlockPos.MutableBlockPos();
        BlockPos middle = center.offset(new BlockPos(0, 0, shape.shift).rotate(door));
        boolean turned = door == Rotation.CLOCKWISE_90 || door == Rotation.COUNTERCLOCKWISE_90;
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX()); x <= Math.min(boundingBox.maxX(), chunkBox.maxX()); x++)
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ()); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ()); z++) {
                double across = (turned ? z - middle.getZ() : x - middle.getX()) / (double) shape.wide, along = (turned ? x - middle.getX() : z - middle.getZ()) / (double) shape.length;
                double edge = shape == Shape.CLEARING || shape == Shape.LAKE ? Math.hypot(across, along) : Math.pow(Math.pow(across, 4) + Math.pow(along, 4), 0.25);
                // Além da borda, um degrau por bloco.
                int slope = edge <= 1 ? 0 : (int) Math.ceil((edge - 1) * shape.wide);
                if (slope > RAMP) continue;
                for (int y = slope + 1; y <= shape.clear; y++) if (!level.getBlockState(pos.set(x, center.getY() + y, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                if (shape == Shape.LAKE && edge * shape.wide <= BASIN + 0.5) {
                    for (int y = 0; y <= HOLLOW; y++) if (!level.getBlockState(pos.set(x, center.getY() - y, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    continue;
                }
                if (shape != Shape.MANOR) turf(level, pos, x, z, slope);
                int depth = slope == 0 ? Math.min(DEEPEST, shape == Shape.CLEARING ? 5 + (int) (24 * Math.sqrt(1 - edge * edge) + noise(x >> 1, z >> 1) * 3) : 3 + (int) (22 * (1 - edge * edge) + noise(x >> 1, z >> 1) * 5)) : ground(level, pos, x, z, slope);
                for (int y = slope; y <= depth; y++)
                    // O gramado da Clareira falsa é liso como o da verdadeira, seja qual for a pedra que havia ali.
                    if (IslandTemplatePiece.soft(level.getBlockState(pos.set(x, center.getY() - y, z))) || shape == Shape.CLEARING && slope == 0 && y < 4) level.setBlock(pos, shape.ground(y - Math.max(0, slope)), 2);
            }
    }

    /** Até onde a rampa desce para encontrar o relevo. Sobre o vazio não há rampa: devolve menos que {@code slope}. */
    private int ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int slope) {
        for (int y = slope; y <= slope + RAMP; y++) if (!IslandTemplatePiece.soft(level.getBlockState(pos.set(x, center.getY() - y, z)))) return y;
        return -1;
    }

    private double noise(int x, int z) { return (Mth.getSeed(x, center.getY(), z) >>> 16 & 0xFFFF) / 65536.0; }
}
