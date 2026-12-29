package dev.somnium.boss.sandman.attack;

import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanAttack;
import dev.somnium.boss.sandman.SandmanRules;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Castelinhos: três torres de areia brotam onde o alvo estava. Quem fica apanha, mas sobe com a torre. */
public class Castles implements SandmanAttack {
    private static final int WAVES = 3, EVERY = 26, LOCK = 20;
    private static final double REACH = 2, HIGH = 5;

    private Vec3 spot = Vec3.ZERO;

    @Override
    public void mark(Sandman boss, ServerLevel level, int tick) {
        if (tick <= 0) aim(boss);
        boss.ring(level, ParticleTypes.WAX_ON, spot, REACH);
    }

    private void aim(Sandman boss) {
        if (boss.target() != null) spot = boss.clamp(boss.target().position());
        else if (spot == Vec3.ZERO) spot = boss.position();
    }

    @Override
    public void warn(Sandman boss, ServerLevel level, int tick) {
        boss.show(Sandman.Act.CASTLES);
        if (tick == 0) boss.playSound(SomniumSounds.of("entity.sandman.pat"), 1.5F, 1);
        boss.faceTarget();
    }

    @Override
    public boolean run(Sandman boss, ServerLevel level, int tick) {
        if (tick % EVERY == 0) sprout(boss, level);
        if (tick / EVERY == WAVES - 1) return tick % EVERY < 10;
        if (tick % EVERY == EVERY - LOCK) aim(boss);
        if (tick % EVERY >= EVERY - LOCK) boss.ring(level, ParticleTypes.WAX_ON, spot, REACH);
        return true;
    }

    private void sprout(Sandman boss, ServerLevel level) {
        BlockPos base = BlockPos.containing(spot);
        level.playSound(null, base, SomniumSounds.of("entity.sandman.sprout"), net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 1);
        Sandman.signal(level, ParticleTypes.CLOUD, spot.x, spot.y + 0.3, spot.z, 25, 1, 0.3, 1, 0.03);
        raise(level, base);
        raise(level, base.above());
        for (Direction side : Direction.Plane.HORIZONTAL) raise(level, base.relative(side));
        for (var player : boss.targets()) {
            Vec3 way = player.position().subtract(spot);
            if (way.horizontalDistance() > REACH || way.y > HIGH || way.y > 1 && !player.onGround()) continue;
            boss.strike(level, player, Attack.CASTLES);
            if (way.y < 2 && level.getBlockState(base.above()).is(SomniumBlocks.SAND_SPIRE)) player.teleportTo(base.getX() + 0.5, base.getY() + 2, base.getZ() + 0.5);
        }
    }

    private static void raise(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(SomniumBlocks.SAND_SPIRE)) {
            SandHubBlockEntity.restart(level, pos, SomniumBlocks.SAND_SPIRE, SandmanRules.SPIRE_TICKS);
            return;
        }
        if (!level.getBlockState(pos).canBeReplaced() || !level.getBlockState(pos.below()).isSolidRender() && !level.getBlockState(pos.below()).is(SomniumBlocks.SAND_SPIRE)) return;
        level.setBlockAndUpdate(pos, SomniumBlocks.SAND_SPIRE.defaultBlockState());
        SandHubBlockEntity.restart(level, pos, SomniumBlocks.SAND_SPIRE, SandmanRules.SPIRE_TICKS);
    }
}
