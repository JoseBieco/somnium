package dev.somnium.worldgen.structure;

import java.util.List;

import dev.somnium.block.DialStoneBlock;
import dev.somnium.entity.Updraft;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A arena inteira. Cada posição é calculada sozinha, então não importa em que ordem os chunks nascem. */
public class DialPiece extends StructurePiece {
    public static final int RADIUS = 18, CLEAR_RADIUS = 28, ISLANDS = 6, ISLAND_DROP = 6;
    /** O relevo vai até 124, e uma árvore passa mais 20. */
    private static final int BOTTOM = -10, TOP = 48, PILLARS = 12, PILLAR_RING = 15, ISLAND_RING = 21, COCOON = 6;
    /** Uma árvore do chunk vizinho pode ter entrado neste depois que ele ficou pronto. */
    private static final int REACH = 8;

    /** Onde fica a marca acesa de cada pilar. */
    public static final int HOUR_HEIGHT = 3;
    /** Altura do meio do casulo sobre o centro do piso. */
    public static final int COCOON_MIDDLE = COCOON + 3;

    private final BlockPos center;
    private final int seed;

    private static boolean isCocoon(int x, int y, int z) {
        double cy = (y - COCOON_MIDDLE) / 3.4, cr = Math.hypot(x, z) / 1.8;
        return y >= COCOON && cy * cy + cr * cr <= 1;
    }

    /** Os blocos do casulo da arena com este centro. */
    public static List<BlockPos> cocoon(BlockPos center) {
        return BlockPos.betweenClosedStream(center.offset(-2, COCOON, -2), center.offset(2, COCOON + 7, 2)).filter(pos -> isCocoon(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ())).map(BlockPos::immutable).toList();
    }

    public DialPiece(BlockPos center, int seed) {
        super(SomniumStructures.DIAL_PIECE, 0, new BoundingBox(center.getX() - CLEAR_RADIUS, center.getY() + BOTTOM, center.getZ() - CLEAR_RADIUS,
            center.getX() + CLEAR_RADIUS, center.getY() + TOP, center.getZ() + CLEAR_RADIUS));
        this.center = center;
        this.seed = seed;
    }

    public DialPiece(CompoundTag tag) {
        super(SomniumStructures.DIAL_PIECE, tag);
        center = new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", DialStructure.FLOOR), tag.getIntOr("Z", 0));
        seed = tag.getIntOr("Seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", center.getX());
        tag.putInt("Y", center.getY());
        tag.putInt("Z", center.getZ());
        tag.putInt("Seed", seed);
    }

    /** O bloco do meio do piso. O altar fica em cima dele. */
    public BlockPos center() { return center; }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        var pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX() - REACH); x <= Math.min(boundingBox.maxX(), chunkBox.maxX() + REACH); x++)
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ() - REACH); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ() + REACH); z++) {
                int dx = x - center.getX(), dz = z - center.getZ();
                if (dx * dx + dz * dz > CLEAR_RADIUS * CLEAR_RADIUS) continue;
                for (int dy = BOTTOM; dy <= TOP; dy++) {
                    BlockState wanted = blockAt(dx, dy, dz);
                    if (level.getBlockState(pos.set(x, center.getY() + dy, z)) != wanted) level.setBlock(pos, wanted, 2 | 16);
                }
            }
        for (int i = 0; i < ISLANDS; i++) {
            BlockPos base = island(i).above();
            if (!chunkBox.isInside(base)) continue;
            var draft = new Updraft(SomniumEntities.UPDRAFT, level.getLevel());
            // O centro de uma ilha de 4×4 fica na quina do bloco.
            draft.setPos(base.getX(), base.getY(), base.getZ());
            level.addFreshEntityWithPassengers(draft);
        }
    }

    /** O bloco a nordeste do centro da ilha, na altura do topo dela. */
    public BlockPos island(int i) {
        double angle = (i + 0.5) * Mth.TWO_PI / ISLANDS;
        return center.offset((int) Math.round(Math.cos(angle) * ISLAND_RING), -ISLAND_DROP, (int) Math.round(Math.sin(angle) * ISLAND_RING));
    }

    private BlockState blockAt(int x, int y, int z) {
        double distance = Math.sqrt(x * x + z * z);
        if (y == 0 && distance <= RADIUS) return dial(floor(x, z, distance));
        if (y == 1 && x == 0 && z == 0) return SomniumBlocks.WEAVER_ALTAR.defaultBlockState();
        if (y > 0) {
            // Casulo: um ovo alto suspenso sobre o altar.
            if (isCocoon(x, y, z)) return SomniumBlocks.WEAVER_COCOON.defaultBlockState();
            int hour = pillar(x, z);
            if (hour >= 0 && y <= pillarHeight(hour)) return dial(y == HOUR_HEIGHT ? DialStoneBlock.HOUR : y == 1 || y == pillarHeight(hour) ? DialStoneBlock.RING : DialStoneBlock.PLAIN);
            return Blocks.AIR.defaultBlockState();
        }
        if (y == -ISLAND_DROP) for (int i = 0; i < ISLANDS; i++) {
            BlockPos at = island(i).subtract(center);
            if (x >= at.getX() - 2 && x < at.getX() + 2 && z >= at.getZ() - 2 && z < at.getZ() + 2) return SomniumBlocks.DENSE_CLOUD.defaultBlockState();
        }
        // A barriga da ilha: funda no meio, irregular na beira.
        int depth = (int) (Math.sqrt(Math.max(0, RADIUS - distance)) * 2.4 + noise(x >> 1, z >> 1) * 2);
        return distance <= RADIUS && -y <= Math.min(depth, -BOTTOM)
            ? (noise(x, y * 57 + z) > 0.8 ? SomniumBlocks.STONE_GEAR : SomniumBlocks.INSOMNIA_STONE).defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static BlockState dial(int part) { return SomniumBlocks.DIAL_STONE.defaultBlockState().setValue(DialStoneBlock.PART, part); }

    /** Um relógio parado: aro, doze horas acesas, dois ponteiros partidos e uma engrenagem em volta do eixo. */
    private int floor(int x, int z, double distance) {
        if (distance > RADIUS - 1.2) return DialStoneBlock.RING;
        for (int hour = 0; hour < PILLARS; hour++) {
            double angle = hour * Mth.TWO_PI / PILLARS, along = x * Math.cos(angle) + z * Math.sin(angle), across = Math.abs(z * Math.cos(angle) - x * Math.sin(angle));
            if (across < 0.6 && along > 11.4 && along < (hour % 3 == 0 ? 13.6 : 12.6)) return DialStoneBlock.HOUR;
        }
        if (distance > 9.4 && distance <= 10.4) return DialStoneBlock.RING;
        if (onHand(x, z, 0.35, 9, 5, 6.5) || onHand(x, z, 2.3, 6.5, 3.5, 4.6)) return DialStoneBlock.HAND;
        if (distance > 1.5 && distance <= 3.2) return DialStoneBlock.GEAR;
        return DialStoneBlock.PLAIN;
    }

    /** Um risco do centro para fora, com um pedaço faltando entre {@code gapFrom} e {@code gapTo}. */
    private static boolean onHand(int x, int z, double angle, double length, double gapFrom, double gapTo) {
        double along = x * Math.cos(angle) + z * Math.sin(angle), across = Math.abs(z * Math.cos(angle) - x * Math.sin(angle));
        return across < 0.75 && along > 1 && along < length && !(along > gapFrom && along < gapTo);
    }

    /** A hora do pilar de 2×2 que ocupa a coluna, ou -1. */
    private static int pillar(int x, int z) {
        for (int hour = 0; hour < PILLARS; hour++) {
            double angle = hour * Mth.TWO_PI / PILLARS;
            int px = (int) Math.round(Math.cos(angle) * PILLAR_RING - 0.5), pz = (int) Math.round(Math.sin(angle) * PILLAR_RING - 0.5);
            if (x >= px && x <= px + 1 && z >= pz && z <= pz + 1) return hour;
        }
        return -1;
    }

    private int pillarHeight(int hour) { return 4 + (int) (noise(hour, 991) * 4); }

    /** De 0 a 1, sempre igual para a mesma arena. */
    private double noise(int a, int b) {
        long mixed = Mth.getSeed(a, seed, b);
        return (mixed >>> 16 & 0xFFFF) / 65536.0;
    }
}
