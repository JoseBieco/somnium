package dev.somnium.travel;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import dev.somnium.Somnium;
import dev.somnium.falseawakening.FalseHeartBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumTriggers;
import dev.somnium.travel.SomniumSavedData.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Entrada e saída do Plano da Insônia. Só roda no servidor. */
public final class DreamTransitions {
    private static final int PORTAL_TICKS = 40, RITUAL_TICKS = 100, BED_TICKS = 40, DARK_TICKS = BED_TICKS + 20;
    private static final double BED_MAX_DISTANCE = 2;

    /** Contagens só em memória: sair do jogo cancela a travessia. */
    private static final Map<ServerPlayer, Integer> IN_PORTAL = new WeakHashMap<>();
    /** Cama em que cada jogador faz o ritual. */
    private static final Map<ServerPlayer, BlockPos> RITUAL = new WeakHashMap<>();

    private static final Map<ServerPlayer, BedUse> USING_BED = new WeakHashMap<>();

    /** @param darkened se a Cegueira que o jogador tem veio daqui */
    private record BedUse(BlockPos bed, Vec3 start, int ticks, boolean darkened) {}

    private DreamTransitions() {}

    public static void tick(ServerPlayer player) {
        tickPortal(player);
        tickRitual(player);
        tickBed(player);
    }

    private static void tickPortal(ServerPlayer player) {
        var inside = player.level().getBlockState(player.blockPosition());
        boolean lie = inside.is(SomniumBlocks.FALSE_AWAKENING_PORTAL);
        if (lie && player.isSpectator()) return;
        if (!lie && !inside.is(SomniumBlocks.AWAKENING_PORTAL)) IN_PORTAL.remove(player);
        else if (IN_PORTAL.merge(player, 1, Integer::sum) >= PORTAL_TICKS) {
            if (!lie) {
                // Dentro de uma Clareira falsa, o único arco de verdade é o do fim.
                FalseHeartBlockEntity.near(player.level(), player.blockPosition()).ifPresent(heart -> heart.exit(player));
                leave(player);
            } else {
                IN_PORTAL.remove(player);
                FalseHeartBlockEntity.near(player.level(), player.blockPosition()).ifPresent(heart -> heart.fall(player));
            }
        }
    }

    private static void tickRitual(ServerPlayer player) {
        BlockPos bed = RITUAL.get(player);
        if (bed == null) return;
        if (!player.isSleeping()) RITUAL.remove(player);
        else if (player.getSleepTimer() >= RITUAL_TICKS) {
            RITUAL.remove(player);
            player.stopSleepInBed(true, true);
            enter(player, new ReturnPoint(player.level().dimension(), bed));
        }
    }

    private static void tickBed(ServerPlayer player) {
        BedUse use = USING_BED.remove(player);
        if (use == null) return;
        boolean cancelled = player.hurtTime > 0 || player.position().distanceTo(use.start) > BED_MAX_DISTANCE || !player.level().getBlockState(use.bed).is(SomniumBlocks.NIGHTMARE_BED);
        if (!cancelled && use.ticks + 1 < BED_TICKS) {
            USING_BED.put(player, new BedUse(use.bed, use.start, use.ticks + 1, use.darkened));
            return;
        }
        if (use.darkened) brighten(player);
        if (cancelled) return;
        if (inPlane(player)) {
            SomniumSavedData.get(player.level().getServer()).setLastBed(player.getUUID(), use.bed);
            leave(player);
        } else {
            enter(player, new ReturnPoint(player.level().dimension(), use.bed));
            SomniumTriggers.NIGHTMARE_BED.trigger(player);
        }
    }

    /** Quem sai do jogo durante a espera desiste da Cama. */
    public static void onDisconnect(ServerPlayer player) {
        BedUse use = USING_BED.remove(player);
        if (use != null && use.darkened) brighten(player);
    }

    private static boolean darken(ServerPlayer player) {
        return !player.hasEffect(MobEffects.BLINDNESS) && player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DARK_TICKS, 0, false, false, false));
    }

    /** Uma Cegueira que chegou durante a espera mostra ícone, e essa fica. */
    private static void brighten(ServerPlayer player) {
        var blindness = player.getEffect(MobEffects.BLINDNESS);
        if (blindness != null && !blindness.showIcon()) player.removeEffect(MobEffects.BLINDNESS);
    }

    private static boolean inPlane(ServerPlayer player) { return player.level().dimension() == Somnium.INSOMNIA_PLANE; }

    /** O jogador acabou de deitar cumprindo {@link RitualRules}. */
    public static void beginRitual(ServerPlayer player, BlockPos bed) { RITUAL.put(player, bed.immutable()); }

    /** O jogador usou uma Cama do Pesadelo. {@code bed} é a cabeceira. */
    public static void beginBed(ServerPlayer player, BlockPos bed) {
        if (!inPlane(player) && player.level().dimension() != Level.OVERWORLD) {
            player.sendOverlayMessage(Component.translatable("somnium.nightmare_bed.wrong_dimension"));
            return;
        }
        // Segurar o botão usa a Cama várias vezes: só a primeira conta.
        BedUse current = USING_BED.get(player);
        if (current == null || !current.bed.equals(bed)) USING_BED.put(player, new BedUse(bed.immutable(), player.position(), 0, darken(player) || current != null && current.darkened));
    }

    /** Leva ao Plano: ao lado da Cama que o Despertador lhe deixou ou da última usada lá para sair ou, sem ela, à Clareira. */
    public static void enter(ServerPlayer player, ReturnPoint from) {
        var server = player.level().getServer();
        ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
        var data = SomniumSavedData.get(server);
        data.setReturnPoint(player.getUUID(), from);
        Clearing.ensurePlaced(plane);
        Vec3 arrival = data.takeWakeBed(player.getUUID()).flatMap(bed -> beside(plane, bed))
            .or(() -> data.lastBed(player.getUUID()).flatMap(bed -> beside(plane, bed)))
            .or(() -> SafeSpot.near(plane, BlockPos.containing(Clearing.ARRIVAL)))
            .orElseGet(() -> Clearing.restoreArrival(plane));
        teleport(player, to(player, plane, arrival));
    }

    private static Optional<Vec3> beside(ServerLevel plane, BlockPos bed) { return plane.getBlockState(bed).is(SomniumBlocks.NIGHTMARE_BED) ? SafeSpot.near(plane, bed) : Optional.empty(); }

    /** Volta para o lado da cama de entrada ou, se ela sumiu, para o ponto de renascimento. */
    public static void leave(ServerPlayer player) {
        var server = player.level().getServer();
        teleport(player, SomniumSavedData.get(server).returnPoint(player.getUUID())
            .flatMap(point -> {
                ServerLevel level = server.getLevel(point.dimension());
                if (level == null || !isBed(level.getBlockState(point.bed()))) return Optional.empty();
                return SafeSpot.near(level, point.bed()).map(pos -> to(player, level, pos));
            })
            .orElseGet(() -> player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING)));
    }

    private static boolean isBed(BlockState state) {
        return state.getBlock() instanceof AbstractBedBlock || state.is(SomniumBlocks.NIGHTMARE_BED);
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
