package dev.somnium.travel;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.registry.SomniumTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** O ponto salvo pelo Pêndulo de Retorno. Fica só em memória: sair do servidor o apaga. */
public final class Rewind {
    public static final int WINDOW = 100, COOLDOWN = 600;
    private static final int RESCUE_COST = 4, SPARK_INTERVAL = 5;
    private static final float RESCUE_HEALTH = 4, NARROW_ESCAPE = 6;
    private static final Map<ServerPlayer, Point> POINTS = new WeakHashMap<>();

    private record Point(ServerLevel level, Vec3 pos, float yaw, float pitch, EntityDimensions body, long until) {}

    private Rewind() {}

    public static boolean isActive(ServerPlayer player) { return POINTS.containsKey(player); }

    public static void save(ServerPlayer player) {
        POINTS.put(player, new Point(player.level(), player.position(), player.getYRot(), player.getXRot(), player.getDimensions(player.getPose()), player.level().getGameTime() + WINDOW));
        player.level().playSound(null, player.blockPosition(), SomniumSounds.of("item.return_pendulum.mark"), SoundSource.PLAYERS, 0.8F, 1);
    }

    /** Segundo uso. Falso, sem gastar nada, se não há como voltar. */
    public static boolean manual(ServerPlayer player, ItemStack pendulum) { return rewind(player, pendulum, 1); }

    /** Golpe fatal ou vazio. */
    public static boolean rescue(ServerPlayer player) {
        if (!isActive(player)) return false;
        for (ItemStack stack : player.getInventory()) if (stack.is(SomniumItems.RETURN_PENDULUM)) {
            if (!rewind(player, stack, RESCUE_COST)) return false;
            player.setHealth(Math.max(player.getHealth(), RESCUE_HEALTH));
            player.clearFire(); // o fogo da lava mataria em seguida
            return true;
        }
        return false;
    }

    private static boolean rewind(ServerPlayer player, ItemStack pendulum, int cost) {
        Point point = POINTS.get(player);
        if (point == null || point.level != player.level()) return false;
        var target = destination(player, point);
        if (target.isEmpty()) return false;
        finish(player);
        pendulum.hurtAndBreak(cost, point.level, player, item -> {});
        player.stopRiding();
        if (player.isSleeping()) player.stopSleeping();
        Vec3 pos = target.get();
        player.teleportTo(point.level, pos.x, pos.y, pos.z, java.util.Set.of(), point.yaw, point.pitch, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        point.level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1, pos.z, 40, 0.3, 0.6, 0.3, 0.05);
        point.level.playSound(null, player.blockPosition(), SomniumSounds.of("item.return_pendulum.rewind"), SoundSource.PLAYERS, 1, 1);
        return true;
    }

    /** O ponto exato, mesmo no ar, se o corpo ainda cabe ali. */
    private static Optional<Vec3> destination(ServerPlayer player, Point point) {
        return point.level.noCollision(player, point.body.makeBoundingBox(point.pos)) ? Optional.of(point.pos) : SafeSpot.near(point.level, BlockPos.containing(point.pos));
    }

    private static void finish(ServerPlayer player) {
        POINTS.remove(player);
        player.getCooldowns().addCooldown(new ItemStack(SomniumItems.RETURN_PENDULUM), COOLDOWN);
    }

    public static void tick(ServerPlayer player) {
        Point point = POINTS.get(player);
        if (point == null) return;
        // O jogo só machuca bem abaixo do fundo, tarde demais para o ponto ainda valer.
        float health = player.getHealth();
        if (player.getY() < player.level().getMinY() && !player.isCreative() && !player.isSpectator() && rescue(player)) {
            if (health < NARROW_ESCAPE) SomniumTriggers.VOID_RESCUE.trigger(player);
            return;
        }
        long left = point.until - point.level.getGameTime();
        if (left < 0) finish(player);
        else if (left % SPARK_INTERVAL == 0) point.level.sendParticles(player, ParticleTypes.END_ROD, true, true, point.pos.x, point.pos.y + 1, point.pos.z, 1, 0.15, 0.4, 0.15, 0);
    }
}
