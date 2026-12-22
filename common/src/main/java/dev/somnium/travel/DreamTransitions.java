package dev.somnium.travel;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.SomniumSavedData.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Entrada e saída do Plano da Insônia. Só roda no servidor. */
public final class DreamTransitions {
    private static final int PORTAL_TICKS = 40, RITUAL_TICKS = 100;

    /** Contagens só em memória: sair do jogo cancela a travessia. */
    private static final Map<ServerPlayer, Integer> IN_PORTAL = new WeakHashMap<>();
    /** Cama em que cada jogador faz o ritual. */
    private static final Map<ServerPlayer, BlockPos> RITUAL = new WeakHashMap<>();

    private DreamTransitions() {}

    public static void tick(ServerPlayer player) {
        if (!player.level().getBlockState(player.blockPosition()).is(SomniumBlocks.AWAKENING_PORTAL)) IN_PORTAL.remove(player);
        else if (IN_PORTAL.merge(player, 1, Integer::sum) >= PORTAL_TICKS) leave(player);

        BlockPos ritualBed = RITUAL.get(player);
        if (ritualBed == null) return;
        if (!player.isSleeping()) RITUAL.remove(player);
        else if (player.getSleepTimer() >= RITUAL_TICKS) {
            RITUAL.remove(player);
            var from = new ReturnPoint(player.level().dimension(), ritualBed);
            player.stopSleepInBed(true, true);
            enter(player, from);
        }
    }

    /** O jogador acabou de deitar cumprindo {@link RitualRules}. */
    public static void beginRitual(ServerPlayer player, BlockPos bed) { RITUAL.put(player, bed.immutable()); }

    public static void enter(ServerPlayer player, ReturnPoint from) {
        var server = player.level().getServer();
        ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
        SomniumSavedData.get(server).setReturnPoint(player.getUUID(), from);
        Clearing.ensurePlaced(plane);
        teleport(player, to(player, plane, Clearing.ARRIVAL));
    }

    /** Volta para o lado da cama de entrada ou, se ela sumiu, para o ponto de renascimento. */
    public static void leave(ServerPlayer player) {
        var server = player.level().getServer();
        teleport(player, SomniumSavedData.get(server).returnPoint(player.getUUID())
            .flatMap(point -> {
                ServerLevel level = server.getLevel(point.dimension());
                if (level == null || !(level.getBlockState(point.bed()).getBlock() instanceof AbstractBedBlock)) return Optional.empty();
                return SafeSpot.near(level, point.bed()).map(pos -> to(player, level, pos));
            })
            .orElseGet(() -> player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING)));
    }

    private static TeleportTransition to(ServerPlayer player, ServerLevel level, Vec3 pos) {
        return new TeleportTransition(level, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.DO_NOTHING);
    }

    private static void teleport(ServerPlayer player, TeleportTransition destination) {
        IN_PORTAL.remove(player);
        player.stopRiding();
        player.teleport(destination);
        player.resetFallDistance();
    }
}
