package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Piso de Pedra de Insônia no alto do Plano, longe dos outros testes, para um mob do mod não perseguir o jogador de outro teste. */
record NightmareArena(ServerLevel level, BlockPos floor) {
    private static final int HALF = 20;

    /** Cada teste usa um {@code slot} só dele. */
    /** Para a mensagem de uma falha: quem mais está na arena, e o que feriu o jogador. */
    String company(ServerPlayer player) {
        return "; por perto " + level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(floor).inflate(32)).stream().map(mob -> mob.getType().toShortString() + " " + mob.blockPosition().subtract(floor).toShortString()).toList() + ", dano " + player.getLastDamageSource() + ", vida " + player.getHealth();
    }

    /** As vagas em uso: dois testes na mesma se desmontavam, e um falhava de vez em quando. */
    private static final java.util.Set<BlockPos> OPEN = new java.util.HashSet<>();

    static NightmareArena open(GameTestHelper helper, int slot) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        return build(helper, plane, new BlockPos(slot * 320, 200, -3000));
    }

    /** No bioma pedido. Os {@code slot} são contados à parte dos de {@link #open}; no Sonho vão de 0 a 7, em volta do centro. */
    static NightmareArena openIn(GameTestHelper helper, int slot, TagKey<Biome> biome) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        double angle = slot * Math.PI / 4;
        BlockPos floor = biome == Somnium.DREAM ? BlockPos.containing(424 * Math.cos(angle), 200, 424 * Math.sin(angle))
            : plane.findClosestBiome3d(found -> found.is(biome), new BlockPos(slot * 640, 200, -6000), 600, 32, 64).getFirst().atY(200);
        helper.assertTrue(plane.getBiome(floor).is(biome), floor + " não é " + biome);
        return build(helper, plane, floor);
    }

    private static NightmareArena build(GameTestHelper helper, ServerLevel plane, BlockPos floor) {
        if (!OPEN.add(floor)) throw new IllegalStateException("Dois testes ao mesmo tempo na vaga em " + floor.toShortString() + ": dê outro número a um deles");
        var arena = new NightmareArena(plane, floor);
        arena.force(true);
        // Um hostil que nascesse por acaso feria quem está na arena, e o teste falhava uma vez em cinco.
        plane.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS, false, plane.getServer());
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor.offset(-HALF, 0, -HALF), arena.floor.offset(HALF, 0, HALF)))
            plane.setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2 | 16);
        await(plane, floor.offset(-HALF, 0, -HALF), floor.offset(HALF, 0, -HALF), floor.offset(-HALF, 0, HALF), floor.offset(HALF, 0, HALF));
        helper.onEachTick(() -> { if (OPEN.contains(floor)) settleLight(plane, floor); });
        return arena;
    }

    /** Espera carregarem áreas já forçadas: antes disso, as buscas do jogo não enxergam quem está nelas. */
    static void await(ServerLevel level, BlockPos... places) {
        long limit = System.nanoTime() + 120_000_000_000L;
        while (!java.util.Arrays.stream(places).allMatch(level::isPositionEntityTicking)) {
            if (System.nanoTime() > limit) throw new IllegalStateException("A área em " + places[0].toShortString() + " não carregou em 2 minutos");
            if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
        }
    }

    /** A luz é refeita em outra thread, e aqui os ticks correm sem pausa: numa máquina de dois processadores ela chegava centenas de ticks depois. */
    static void settleLight(ServerLevel level, BlockPos center) {
        var light = level.getChunkSource().getLightEngine();
        var pending = new java.util.ArrayList<java.util.concurrent.CompletableFuture<?>>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) pending.add(light.waitForPendingTasks((center.getX() >> 4) + x, (center.getZ() >> 4) + z));
        var all = java.util.concurrent.CompletableFuture.allOf(pending.toArray(java.util.concurrent.CompletableFuture[]::new));
        while (!all.isDone()) {
            light.tryScheduleUpdate();
            java.util.concurrent.locks.LockSupport.parkNanos(20_000);
        }
    }

    private void force(boolean on) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((floor.getX() >> 4) + x, (floor.getZ() >> 4) + z, on);
    }

    void close() {
        OPEN.remove(floor);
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
