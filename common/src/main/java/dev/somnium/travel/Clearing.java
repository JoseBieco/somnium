package dev.somnium.travel;

import dev.somnium.Somnium;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import dev.somnium.entity.SleepingStatue;
import dev.somnium.entity.SleepingStatue.Who;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Clareira do Despertar: ilha fixa no centro do Plano, com o arco de saída. */
public final class Clearing {
    public static final Vec3 ARRIVAL = new Vec3(0.5, 101, 8.5);

    private static final int FLOOR = 100, RADIUS = 24, CLEAR_RADIUS = 28, CLEAR_TOP = 148;
    // CLEAR_TOP: o relevo vai até 124 e uma árvore passa mais 20 blocos.
    /** As árvores ficam em (±14, ±14), longe da chegada e do arco. */
    private static final int TREE = 14;
    private static final double STATUES = 9;

    private Clearing() {}

    /** Constrói a Clareira na primeira visita do mundo. Depois disso, o que os jogadores mudarem fica. */
    public static void ensurePlaced(ServerLevel plane) {
        var data = SomniumSavedData.get(plane.getServer());
        if (data.isClearingPlaced()) return;
        for (BlockPos pos : BlockPos.betweenClosed(-CLEAR_RADIUS, FLOOR + 1, -CLEAR_RADIUS, CLEAR_RADIUS, CLEAR_TOP, CLEAR_RADIUS)) {
            if (Math.hypot(pos.getX(), pos.getZ()) <= CLEAR_RADIUS && !plane.getBlockState(pos).isAir()) set(plane, pos, Blocks.AIR);
        }
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) {
            double d = Math.hypot(x, z) / RADIUS;
            if (d > 1) continue;
            long thickness = 1 + Math.round(10 * Math.sqrt(1 - d * d));
            for (int depth = 0; depth < thickness; depth++) {
                set(plane, new BlockPos(x, FLOOR - depth, z),
                    depth == 0 ? SomniumBlocks.DREAM_GRASS_BLOCK : depth <= 2 ? SomniumBlocks.DREAM_DIRT : SomniumBlocks.DREAM_STONE);
            }
        }
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) {
            set(plane, new BlockPos(x, FLOOR + y, 0), Math.abs(x) == 2 || y == 4 ? SomniumBlocks.AWAKENING_FRAME : SomniumBlocks.AWAKENING_PORTAL);
        }
        plane.registryAccess().lookupOrThrow(Registries.FEATURE).getOptional(SomniumBlocks.DREAM_TREE).ifPresent(tree -> {
            for (int x : new int[] {-TREE, TREE}) for (int z : new int[] {-TREE, TREE})
                tree.place(plane, plane.getChunkSource().getGenerator(), plane.getRandom(), new BlockPos(x, FLOOR + 1, z));
        });
        data.markClearingPlaced();
    }

    /** Os cinco, dormindo em meia-lua atrás do arco, quando chega perto alguém que venceu o Desperto. Só quem o venceu os vê. Onde houver algo construído, não há estátua. */
    public static void tickStatues(ServerPlayer player) {
        ServerLevel plane = player.level();
        if (player.tickCount % 40 != 0 || plane.dimension() != Somnium.INSOMNIA_PLANE || player.position().distanceToSqr(ARRIVAL) > RADIUS * RADIUS || !SomniumSavedData.get(plane.getServer()).hasBeatenAwakened(player.getUUID())) return;
        var here = plane.getEntitiesOfClass(SleepingStatue.class, new AABB(BlockPos.containing(ARRIVAL)).inflate(RADIUS));
        for (Who who : Who.values()) {
            BlockPos spot = statue(who);
            if (!plane.areEntitiesLoaded(ChunkPos.pack(spot))) continue;
            boolean free = plane.getBlockState(spot).canBeReplaced() && plane.getBlockState(spot.above()).canBeReplaced();
            var there = here.stream().filter(one -> one.who() == who).toList();
            if (!free) there.forEach(SleepingStatue::discard);
            if (!free || !there.isEmpty()) continue;
            SleepingStatue.place(plane, who, Vec3.atBottomCenterOf(spot), (float) Math.toDegrees(Math.atan2(spot.getX(), -spot.getZ())));
        }
    }

    public static BlockPos statue(Who who) {
        double angle = Math.toRadians(150 - 30 * who.ordinal());
        return BlockPos.containing(STATUES * Math.cos(angle), FLOOR + 1, -STATUES * Math.sin(angle));
    }

    /** Refaz só o ponto de chegada, para quando não sobrou lugar seguro em volta. O que estava lá é dropado. */
    static Vec3 restoreArrival(ServerLevel plane) {
        BlockPos feet = BlockPos.containing(ARRIVAL);
        plane.destroyBlock(feet, true);
        plane.destroyBlock(feet.above(), true);
        if (!plane.getBlockState(feet.below()).isFaceSturdy(plane, feet.below(), Direction.UP)) set(plane, feet.below(), SomniumBlocks.DREAM_GRASS_BLOCK);
        return ARRIVAL;
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
