package dev.somnium.worldgen.structure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.worldgen.structure.CryptLayout.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A Cripta inteira em uma peça. Alturas contadas do chão do terreno: piso em -3, três de espaço, teto em +1.
 * O teto fica à vista onde o relevo é baixo; onde é alto, um vale aberto leva até a escada.
 */
public class CryptPiece extends StructurePiece {
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/paralysis_crypt"));
    static final int ROOF = 1;
    private static final int HALF = CryptLayout.SIZE / 2, FLOOR = -3, TOP = 8, DELL = 7;

    private final BlockPos ground;
    private final long seed;
    private final CryptLayout layout;
    private final Map<Spot, Decor> decor = new HashMap<>();

    /** O que uma coluna tem além de parede e ar. {@code null} deixa como está. */
    private record Decor(BlockState feet, BlockState middle, BlockState head) {}

    public CryptPiece(BlockPos ground, long seed) {
        super(SomniumStructures.CRYPT_PIECE, 0, new BoundingBox(ground.getX() - HALF, ground.getY() + FLOOR, ground.getZ() - HALF,
            ground.getX() - HALF + CryptLayout.SIZE - 1, ground.getY() + TOP, ground.getZ() - HALF + CryptLayout.SIZE - 1));
        this.ground = ground;
        this.seed = seed;
        layout = CryptLayout.generate(seed);
        decorate();
    }

    public CryptPiece(CompoundTag tag) {
        super(SomniumStructures.CRYPT_PIECE, tag);
        ground = new BlockPos(boundingBox.minX() + HALF, boundingBox.minY() - FLOOR, boundingBox.minZ() + HALF);
        seed = tag.getLongOr("Seed", 0);
        layout = CryptLayout.generate(seed);
        decorate();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) { tag.putLong("Seed", seed); }

    public CryptLayout layout() { return layout; }

    /** A posição do pé, no canto de menor x e z do espaço. */
    public BlockPos feet(Spot spot) { return ground.offset(spot.x() - HALF, FLOOR + 1, spot.z() - HALF); }

    private void decorate() {
        BlockState mist = SomniumBlocks.SOLID_MIST.defaultBlockState(), log = SomniumBlocks.PARALYSIS_LOG.defaultBlockState(), web = SomniumBlocks.SPECTRAL_COBWEB.defaultBlockState();
        for (Spot spot : layout.mist()) decor.put(spot, new Decor(mist, mist, mist));
        for (var room : layout.rooms()) {
            // Tronco em três cantos e uma mão de pedra no outro; o canto da porta nunca fica no caminho, porque ela tem 2 de largura.
            for (int i = 0; i < 4; i++) {
                Spot corner = new Spot(room.x() + (i % 2) * 4, room.z() + (i / 2) * 4);
                if (byDoor(corner)) continue;
                decor.put(corner, i == (seed & 3) ? new Decor(SomniumBlocks.PALE_FINGERS.defaultBlockState(), null, web) : new Decor(log, log, log));
            }
            Direction door = Direction.getApproximateNearest(room.doorX(), 0, room.doorZ());
            decor.put(new Spot(room.x() + 2, room.z() + 2), new Decor(Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, door), null, null));
            Spot eye = new Spot(room.x() + 2 - 2 * room.doorX(), room.z() + 2 - 2 * room.doorZ());
            decor.put(eye, new Decor(SomniumBlocks.SLEEPLESS_EYE.defaultBlockState(), null, web));
        }
    }

    private boolean byDoor(Spot corner) {
        for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            Spot next = new Spot(corner.x() + side[0], corner.z() + side[1]);
            boolean inRoom = layout.rooms().stream().anyMatch(r -> next.x() >= r.x() && next.x() < r.x() + 5 && next.z() >= r.z() && next.z() < r.z() + 5);
            if (!inRoom && !layout.isWall(next.x(), next.z())) return true;
        }
        return false;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
        var pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX()); x <= Math.min(boundingBox.maxX(), chunkBox.maxX()); x++)
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ()); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ()); z++) {
                int dx = x - boundingBox.minX(), dz = z - boundingBox.minZ();
                for (int y = FLOOR; y <= ROOF; y++) level.setBlock(pos.set(x, ground.getY() + y, z), blockAt(dx, y, dz), 2);
                // O vale: quanto mais longe da escada, mais alto o terreno pode ficar. Um degrau por vez.
                double far = Math.hypot(dx - HALF + 0.5, dz - 22);
                for (int y = ROOF + 1 + (int) Math.max(0, (far - DELL) / 2); y <= TOP; y++) {
                    BlockState wanted = gate(dx, y, dz);
                    if (!level.getBlockState(pos.set(x, ground.getY() + y, z)).isAir() || !wanted.isAir()) level.setBlock(pos, wanted, 2);
                }
                // Colunas partidas perto da borda, só onde o teto está à vista.
                int height = column(dx, dz);
                if (height > 0 && level.getBlockState(pos.set(x, ground.getY() + ROOF + 1, z)).canBeReplaced())
                    for (int y = 1; y <= height; y++) level.setBlock(pos.set(x, ground.getY() + ROOF + y, z), (y == 1 ? SomniumBlocks.POLISHED_INSOMNIA_STONE : SomniumBlocks.INSOMNIA_BRICKS).defaultBlockState(), 2);
                if (level.getBlockEntity(pos.set(x, ground.getY() + FLOOR + 1, z)) instanceof RandomizableContainer)
                    RandomizableContainer.setBlockEntityLootTable(level, random, pos.immutable(), LOOT);
            }
        IslandTemplatePiece.support(level, boundingBox, chunkBox);
        spawn(level, chunkBox, layout.sentinels(), SomniumEntities.PARALYSIS_SENTINEL);
        spawn(level, chunkBox, layout.crawlers(), SomniumEntities.CRAWLING_PHANTOM);
    }

    private BlockState blockAt(int x, int y, int z) {
        Spot stair = layout.entrance();
        boolean shaft = x >= stair.x() && x <= stair.x() + 1;
        if (y == ROOF) return shaft && z > stair.z() && z <= stair.z() + 4 ? Blocks.AIR.defaultBlockState() : stone(x, y, z, 0.15);
        if (y == FLOOR) {
            Decor here = decor.get(new Spot(x, z));
            // As plantas só vivem sobre a pedra natural.
            if (here != null && (here.feet.is(SomniumBlocks.PALE_FINGERS) || here.feet.is(SomniumBlocks.SLEEPLESS_EYE))) return SomniumBlocks.INSOMNIA_STONE.defaultBlockState();
            return stone(x, y, z, 0.3);
        }
        int step = z - stair.z() - 2;
        if (shaft && step >= 0 && step < 3) {
            int height = FLOOR + 1 + step;
            return y < height ? SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState()
                : y == height ? SomniumBlocks.INSOMNIA_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH) : Blocks.AIR.defaultBlockState();
        }
        if (layout.isWall(x, z)) return stone(x, y, z, 0.15);
        Decor here = decor.get(new Spot(x, z));
        BlockState block = here == null ? null : y == FLOOR + 1 ? here.feet : y == FLOOR + 2 ? here.middle : here.head;
        return block == null ? Blocks.AIR.defaultBlockState() : block;
    }

    /** O que fica em cima do teto: dois troncos e uma verga na beira da escada, para a entrada se ver de longe. */
    private BlockState gate(int x, int y, int z) {
        Spot stair = layout.entrance();
        if (z == stair.z() + 5 && y <= ROOF + 5) {
            if (x == stair.x() - 1 || x == stair.x() + 2) return SomniumBlocks.PARALYSIS_LOG.defaultBlockState();
            if ((x == stair.x() || x == stair.x() + 1) && y == ROOF + 5) return SomniumBlocks.PARALYSIS_PLANKS.defaultBlockState();
        }
        return Blocks.AIR.defaultBlockState();
    }

    /** Uma coluna de 2×2 a cada 6 blocos do contorno, de 1 a 5 de altura e quebrada torta. */
    private int column(int x, int z) {
        int edge = Math.min(Math.min(x, z), Math.min(CryptLayout.SIZE - 1 - x, CryptLayout.SIZE - 1 - z));
        if (edge < 1 || edge > 2 || (x - 1) % 6 > 1 || (z - 1) % 6 > 1) return 0;
        if (z > HALF && (x - 1) / 6 == (HALF - 1) / 6) return 0; // na frente da boca do Rosto
        return 2 + (int) (Mth.getSeed((x - 1) / 6, (int) seed + 7, (z - 1) / 6) >>> 20 & 3) - ((x + z) & 1);
    }

    /** Tijolo com manchas de pedra natural, em blocos de 3×3, para o piso ter trechos e não pontinhos. */
    private BlockState stone(int x, int y, int z, double natural) {
        double noise = (Mth.getSeed(x / 3, (int) seed + (y == FLOOR ? 0 : 31), z / 3) >>> 16 & 0xFFFF) / 65536.0;
        Block block = noise < natural ? SomniumBlocks.INSOMNIA_STONE : SomniumBlocks.INSOMNIA_BRICKS;
        return block.defaultBlockState();
    }

    private void spawn(WorldGenLevel level, BoundingBox chunkBox, List<Spot> spots, EntityType<? extends Mob> type) {
        for (Spot spot : spots) {
            BlockPos feet = feet(spot);
            if (!chunkBox.isInside(feet)) continue;
            Mob mob = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (mob == null) continue;
            // No meio dos 2 de largura.
            mob.snapTo(feet.getX() + 1, feet.getY(), feet.getZ() + 1, Mth.wrapDegrees(spot.x() * 90F), 0);
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), EntitySpawnReason.STRUCTURE, null);
            level.addFreshEntityWithPassengers(mob);
        }
    }
}
