package dev.somnium.worldgen.structure;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** O Labirinto inteiro em uma peça: piso de grama, paredes de folha e um baú no centro. */
public class MazePiece extends StructurePiece {
    public static final int WALL = 3;
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/lavender_maze"));
    /** O relevo pode subir 6 blocos acima do piso: tudo até aqui fica livre. */
    private static final int HALF = MazeLayout.SIZE / 2, TOP = 8;

    private final long seed;
    private final Rotation door;
    private final MazeLayout layout;

    /** {@code door} leva a entrada, que fica ao sul no desenho, para o lado mais fácil. */
    public MazePiece(BlockPos floor, long seed, Rotation door) {
        super(SomniumStructures.MAZE_PIECE, 0, new BoundingBox(floor.getX() - HALF, floor.getY(), floor.getZ() - HALF, floor.getX() + HALF, floor.getY() + TOP, floor.getZ() + HALF));
        this.seed = seed;
        this.door = door;
        layout = MazeLayout.generate(seed);
    }

    public MazePiece(CompoundTag tag) {
        super(SomniumStructures.MAZE_PIECE, tag);
        seed = tag.getLongOr("Seed", 0);
        door = Rotation.values()[tag.getIntOr("Turn", 0)];
        layout = MazeLayout.generate(seed);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("Seed", seed);
        tag.putInt("Turn", door.ordinal());
    }

    /** O piso do ponto {@code x, z} do desenho. */
    public BlockPos floor(int x, int z) {
        return new BlockPos(boundingBox.minX() + HALF, boundingBox.minY(), boundingBox.minZ() + HALF).offset(new BlockPos(x - HALF, 0, z - HALF).rotate(door));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        for (int x = 0; x < MazeLayout.SIZE; x++) for (int z = 0; z < MazeLayout.SIZE; z++) {
            BlockPos floor = floor(x, z);
            if (!chunkBox.isInside(floor)) continue;
            level.setBlock(floor, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
            for (int y = 1; y <= TOP; y++) level.setBlock(floor.above(y), blockAt(x, y, z), 2);
            if (level.getBlockEntity(floor.above()) instanceof RandomizableContainer) RandomizableContainer.setBlockEntityLootTable(level, random, floor.above(), LOOT);
        }
        IslandTemplatePiece.support(level, boundingBox, chunkBox);
    }

    private BlockState blockAt(int x, int y, int z) {
        BlockState air = Blocks.AIR.defaultBlockState();
        boolean gate = z == MazeLayout.SIZE - 1 && Math.abs(x - MazeLayout.ENTRANCE) == 1;
        if (gate && y == WALL + 1) return Blocks.LANTERN.defaultBlockState();
        if (y > WALL) return air;
        if (gate) return SomniumBlocks.DREAM_LOG.defaultBlockState();
        // Longe de tronco, folha sem esta marca cairia.
        if (layout.isWall(x, z)) return SomniumBlocks.DREAM_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        if (y > 1) return air;
        if (x == MazeLayout.CENTER && z == MazeLayout.CENTER) return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, door.rotate(Direction.SOUTH));
        boolean corner = Math.abs(x - MazeLayout.CENTER) == 1 && Math.abs(z - MazeLayout.CENTER) == 1;
        return corner || (Mth.getSeed(x, (int) seed, z) >>> 16 & 3) == 0 ? SomniumBlocks.SPECTRAL_LAVENDER.defaultBlockState() : air;
    }
}
