package dev.somnium.boss.awake;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import dev.somnium.boss.AwakenedRules;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.worldgen.structure.DialPiece;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Do João Pestana: a areia cai nos olhos, e duas marés atravessam o Mostrador. O altar é alto o bastante para fugir delas, e vira a fonte que lava o rosto. */
public final class SandTide implements Borrowed {
    private static final int WARNING = 45, CYCLE = 115;
    private static final double SPEED = 0.6, BAND = 5, HIGH = 0.6, HALF = DialPiece.RADIUS, SUNK = 0.65, RISE = 3;

    private final Set<Entity> struck = new HashSet<>();
    private final Set<UUID> sandy = new HashSet<>();
    private Direction way = Direction.NORTH;
    private @Nullable BorrowedPiece wave;

    @Override
    public void tick(NightmareWeaver boss, ServerLevel level, int tick) {
        if (tick == 0) for (ServerPlayer player : boss.inside()) for (int i = 0; i < AwakenedRules.FIRST_GRAINS; i++) grain(level, player);
        Vec3 altar = WeaverArena.above(boss.center(), 1);
        level.sendParticles(ParticleTypes.SPLASH, true, true, altar.x, altar.y + 0.1, altar.z, 3, 0.25, 0.1, 0.25, 0.1);
        if (tick >= 2 * CYCLE) return; // só duas
        int now = tick % CYCLE;
        if (now == 0) {
            way = Direction.Plane.HORIZONTAL.getRandomDirection(boss.getRandom());
            struck.clear();
            boss.playSound(SomniumSounds.of("entity.sandman.tide"), 3, 1);
        }
        if (now < WARNING) {
            if (now % 2 == 0) row(boss, level, -HALF + 0.5 + now % 20 * 0.2);
            return;
        }
        double front = -HALF + SPEED * (now - WARNING);
        if (front - BAND >= HALF) {
            drop();
            return;
        }
        if (wave == null) {
            wave = BorrowedPiece.raise(SomniumEntities.WEAVER_TIDE, level, boss, WeaverArena.above(boss.center(), -SUNK));
            wave.setYRot(way.toYRot());
        }
        double sunk = Math.clamp(Math.max((front - HALF) / BAND, 1 - (front + HALF) / RISE), 0, 1);
        Vec3 crest = WeaverArena.above(boss.center(), -SUNK * sunk).relative(way, front);
        wave.setPos(crest);
        for (int side = -15; side <= 15; side += 3) {
            Vec3 at = crest.relative(way.getClockWise(), side);
            if (WeaverArena.distance(boss.center(), at) <= HALF) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), true, true, at.x, WeaverArena.above(boss.center(), 0.4).y, at.z, 5, 1, 0.2, 0.4, 0);
        }
        if (now % 12 == 0) boss.playSound(SomniumSounds.of("entity.sandman.wave"), 2, 1);
        for (ServerPlayer player : boss.inside()) {
            Vec3 out = player.position().subtract(WeaverArena.above(boss.center(), 0));
            double along = out.x * way.getStepX() + out.z * way.getStepZ();
            if (along > front || along < front - BAND || out.y < -1 || out.y > HIGH || out.horizontalDistance() > HALF) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 1, true, false));
            // Quem acabou de levar outro golpe ainda não sente: tenta de novo no próximo tick.
            if (!struck.contains(player) && player.hurtServer(level, boss.damageSources().mobAttack(boss), SandmanRules.damage(SandmanRules.Attack.TIDE))) {
                struck.add(player);
                grain(level, player);
            }
        }
    }

    /** Uma fileira de lado a lado, onde a maré vai nascer. */
    private void row(NightmareWeaver boss, ServerLevel level, double along) {
        for (double side = -HALF; side <= HALF; side++) {
            Vec3 at = WeaverArena.above(boss.center(), 0.12).relative(way, along).relative(way.getClockWise(), side);
            if (WeaverArena.distance(boss.center(), at) <= HALF) level.sendParticles(ParticleTypes.WAX_ON, true, true, at.x, at.y, at.z, 1, 0.1, 0, 0.1, 0);
        }
    }

    public static int grains(ServerPlayer player) {
        var sand = player.getEffect(SomniumEffects.SAND);
        return sand == null ? 0 : sand.getAmplifier() + 1;
    }

    private void grain(ServerLevel level, ServerPlayer player) {
        sandy.add(player.getUUID());
        int grains = Math.min(AwakenedRules.MOST_GRAINS, grains(player) + 1);
        player.addEffect(new MobEffectInstance(SomniumEffects.SAND, AwakenedRules.BORROW_TICKS, grains - 1, true, false, false));
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), player.getX(), player.getEyeY() + 1, player.getZ(), 12, 0.3, 0.2, 0.3, 0);
    }

    /** O altar lava o rosto. @return se havia o que lavar */
    public static boolean wash(ServerLevel level, ServerPlayer player) {
        int washed = grains(player);
        if (washed == 0) return false;
        player.removeEffect(SomniumEffects.SAND);
        level.playSound(null, player.blockPosition(), SomniumSounds.of("block.sand_fountain.wash"), SoundSource.BLOCKS, 1.5F, 1);
        level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getEyeY(), player.getZ(), 30, 0.3, 0.2, 0.3, 0.1);
        if (washed >= SandmanRules.CLEAR_GRAINS) player.addEffect(new MobEffectInstance(SomniumEffects.CLEAR_EYES, SandmanRules.CLEAR_TICKS, 0, true, true, true));
        return true;
    }

    private void drop() {
        if (wave != null) wave.discard();
        wave = null;
    }

    @Override
    public void stop(NightmareWeaver boss, ServerLevel level) {
        drop();
        for (UUID id : sandy) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) player.removeEffect(SomniumEffects.SAND);
        }
    }
}
