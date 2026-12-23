package dev.somnium.worldgen.structure;

import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** O poço de escada que atravessa a ilha até a estrutura pendurada, com um arco na boca. */
public class WellPiece extends StructurePiece {
    /** {@code HALL}: metade da base pendurada, cujas paredes sobem até encostar na rocha. */
    private static final int REACH = 9, HALL = 7, ARCH = 5, RISE = 12;

    private final BlockPos mouth;
    private final int underside;
    private final Rotation rotation;

    /** {@code mouth} é o bloco de cima da ilha; {@code underside}, o Y do teto da estrutura pendurada. */
    public WellPiece(BlockPos mouth, int underside, Rotation rotation) {
        super(SomniumStructures.WELL_PIECE, 0, new BoundingBox(mouth.getX() - REACH, underside, mouth.getZ() - REACH, mouth.getX() + REACH, mouth.getY() + ARCH + 3, mouth.getZ() + REACH));
        this.mouth = mouth;
        this.underside = underside;
        this.rotation = rotation;
    }

    public WellPiece(CompoundTag tag) {
        super(SomniumStructures.WELL_PIECE, tag);
        mouth = new BlockPos(boundingBox.minX() + REACH, boundingBox.maxY() - ARCH - 3, boundingBox.minZ() + REACH);
        underside = boundingBox.minY();
        rotation = Rotation.values()[tag.getIntOr("Turn", 0)];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) { tag.putInt("Turn", rotation.ordinal()); }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        BlockPos rungs = new BlockPos(0, 0, -1).rotate(rotation);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, rotation.rotate(Direction.SOUTH));
        BlockState brick = SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX()); x <= Math.min(boundingBox.maxX(), chunkBox.maxX()); x++)
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ()); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ()); z++) {
                int dx = x - mouth.getX(), dz = z - mouth.getZ(), ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (ring == HALL) rise(level, pos.set(x, underside + 1, z), brick);
                if (ring <= 2) {
                    for (int y = underside + 1; y <= mouth.getY(); y++)
                        level.setBlock(pos.set(x, y, z), ring == 2 ? y == mouth.getY() ? SomniumBlocks.POLISHED_INSOMNIA_STONE.defaultBlockState() : brick : dx == rungs.getX() && dz == rungs.getZ() ? ladder : air, 2);
                }
                level(level, pos, x, z, ring);
                BlockState arch = arch(dx, dz);
                if (arch != null) for (int y = 1; y <= ARCH; y++) level.setBlock(pos.set(x, mouth.getY() + y, z), arch, 2);
                if (rotatedZ(dx, dz) == -2 && Math.abs(rotatedX(dx, dz)) <= 2) level.setBlock(pos.set(x, mouth.getY() + ARCH + 1, z),
                    rotatedX(dx, dz) == 0 ? SomniumBlocks.STONE_GEAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, rotation.rotate(Direction.SOUTH).getAxis()) : brick, 2);
            }
    }

    /** A base da ilha é irregular: a parede do primeiro andar sobe até encostar nela. Onde não encosta, para na altura do forro. */
    private static void rise(WorldGenLevel level, BlockPos.MutableBlockPos pos, BlockState brick) {
        int height = 0, start = pos.getY();
        while (height < RISE && level.getBlockState(pos.setY(start + height)).isAir()) height++;
        if (height < RISE) for (int i = 0; i < height; i++) level.setBlock(pos.setY(start + i), brick, 2);
    }

    /** Aplaina a volta da boca, um degrau por bloco: nem morro tapando, nem penhasco em volta. */
    private void level(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int ring) {
        int slope = Math.max(0, ring - 3);
        for (int y = mouth.getY() + 1 + slope / 2; y <= boundingBox.maxY(); y++)
            if (!level.getBlockState(pos.set(x, y, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        if (ring <= 2) return;
        int wanted = mouth.getY() - slope;
        int ground = wanted;
        while (ground > underside && ground > wanted - RISE && IslandTemplatePiece.soft(level.getBlockState(pos.set(x, ground, z)))) ground--;
        if (IslandTemplatePiece.soft(level.getBlockState(pos.set(x, ground, z)))) return;
        for (int y = ground + 1; y <= wanted; y++) level.setBlock(pos.set(x, y, z), SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
    }

    /** Dois pilares atrás da escada. */
    private BlockState arch(int dx, int dz) {
        return rotatedZ(dx, dz) == -2 && Math.abs(rotatedX(dx, dz)) == 2 ? SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState() : null;
    }

    private int rotatedX(int dx, int dz) { return new BlockPos(dx, 0, dz).rotate(back()).getX(); }

    private int rotatedZ(int dx, int dz) { return new BlockPos(dx, 0, dz).rotate(back()).getZ(); }

    private Rotation back() {
        return rotation == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : rotation == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : rotation;
    }
}
