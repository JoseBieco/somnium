package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Piso de Pedra de Insônia no alto do Plano, longe dos outros testes, para um mob do mod não perseguir o jogador de outro teste. */
record NightmareArena(ServerLevel level, BlockPos floor) {
    private static final int HALF = 20;

    /** Cada teste usa um {@code slot} só dele. */
    static NightmareArena open(GameTestHelper helper, int slot) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        var arena = new NightmareArena(plane, new BlockPos(slot * 320, 200, -3000));
        arena.force(true);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor.offset(-HALF, 0, -HALF), arena.floor.offset(HALF, 0, HALF)))
            plane.setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2 | 16);
        return arena;
    }

    private void force(boolean on) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((floor.getX() >> 4) + x, (floor.getZ() >> 4) + z, on);
    }

    void close() {
        level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(floor).inflate(60), e -> !(e instanceof ServerPlayer)).forEach(e -> e.discard());
        force(false);
    }

    /** {@code y} 1 é em pé no piso. */
    Vec3 at(double x, double y, double z) { return Vec3.atBottomCenterOf(floor).add(x, y, z); }

    ServerPlayer player(GameTestHelper helper, double x, double z) {
        ServerPlayer player = TestPlayers.join(helper, new Vec3(1, 2, 1));
        Vec3 pos = at(x, 1, z);
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), 0, 0, true);
        // O cliente confirmaria as duas coisas; sem elas o jogador fica invulnerável.
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        player.getFoodData().setFoodLevel(10); // sem cura natural
        player.setOnGround(true);
        return player;
    }

    <T extends Mob> T spawn(EntityType<T> type, double x, double y, double z) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        Vec3 pos = at(x, y, z);
        mob.snapTo(pos.x, pos.y, pos.z, 0, 0);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }
}
