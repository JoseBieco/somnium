package dev.somnium.boss.attack;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverArena;
import dev.somnium.boss.WeaverAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Linha reta até onde o alvo estava no começo do aviso. Quem erra fica pairando, com a guarda aberta. */
public final class Dive implements WeaverAttack {
    public static final double HOVER = 1.5;
    private static final double SPEED = 1.2, CEILING = 22, CORE = 0.5;
    private static final float DAMAGE = 12;
    private static final int OPEN_TICKS = 50;

    /** Se errar abre a guarda. Na Espiral, só o fim dela abre. */
    private final boolean opens;
    private final Set<ServerPlayer> touched = new HashSet<>();
    private @Nullable Vec3 end;
    private boolean hit;

    public Dive(boolean opens) { this.opens = opens; }

    @Override
    public boolean steers() { return true; }

    @Override
    public void warn(NightmareWeaver boss, int tick) {
        boss.setDeltaMovement(Vec3.ZERO);
        boss.show(NightmareWeaver.Act.SCREAM);
        if (!(boss.level() instanceof ServerLevel level)) return;
        if (tick == 0) {
            var target = boss.pickTarget();
            if (target != null) end = end(level, boss.position(), target.position(), boss.center());
        }
        if (end == null) return;
        boss.face(end);
        // A linha do golpe, do corpo ao fim: dá para ver de que lado sair. Os "true" a mostram com partículas no mínimo e a mais de 32 blocos.
        Vec3 way = end.subtract(boss.position());
        for (double at = level.getRandom().nextDouble() * 0.2; at < 1; at += 0.2) {
            Vec3 dot = boss.position().add(way.scale(at));
            level.sendParticles(ParticleTypes.CRIT, true, true, dot.x, dot.y + 0.4, dot.z, 1, 0.1, 0.1, 0.1, 0);
        }
        double angle = tick * 0.9;
        level.sendParticles(ParticleTypes.WITCH, true, true, end.x + Math.cos(angle) * NightmareWeaver.HALF_WIDTH, end.y - HOVER + 0.1, end.z + Math.sin(angle) * NightmareWeaver.HALF_WIDTH, 2, 0, 0, 0, 0);
    }

    @Override
    public boolean run(NightmareWeaver boss, int tick) {
        if (end == null || !(boss.level() instanceof ServerLevel level)) return false;
        strike(level, boss);
        if (boss.position().distanceToSqr(end) > 1.0E-4) {
            boss.show(NightmareWeaver.Act.DIVE);
            boss.flyTo(end, SPEED);
            return true;
        }
        if (opens && !hit) boss.open(OPEN_TICKS, WeaverArena.pull(boss.center(), end, WeaverArena.INNER), false);
        return false;
    }

    /** Fere quem está no corpo dele e um pouco abaixo: quem se agacha não escapa. */
    private void strike(ServerLevel level, NightmareWeaver boss) {
        AABB reach = boss.getBoundingBox().expandTowards(0, -1, 0);
        if (level.getGameRules().get(GameRules.MOB_GRIEFING))
            for (BlockPos pos : BlockPos.betweenClosed(reach.deflate(1.0E-3))) {
                var state = level.getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0 && state.getFluidState().isEmpty()) level.destroyBlock(pos, true, boss);
            }
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, reach, player -> player.isAlive() && !player.isSpectator()))
            if (touched.add(player)) hit |= player.hurtServer(level, boss.damageSources().mobAttack(boss), DAMAGE);
    }

    /** Onde o mergulho termina: sobre o alvo, até as ilhas em volta, antes do primeiro bloco que nada quebra. */
    public static Vec3 end(ServerLevel level, Vec3 from, Vec3 aim, BlockPos center) {
        double floor = WeaverArena.above(center, 0).y;
        Vec3 near = WeaverArena.pull(center, aim, WeaverArena.REACH), goal = new Vec3(near.x, Math.clamp(near.y, floor + HOVER, floor + CEILING), near.z);
        int steps = Math.max(1, Mth.ceil(from.distanceTo(goal) * 4));
        Vec3 last = from;
        for (int i = 1; i <= steps; i++) {
            Vec3 next = from.lerp(goal, (double) i / steps);
            AABB core = new AABB(next.x - CORE, next.y, next.z - CORE, next.x + CORE, next.y + CORE * 2, next.z + CORE);
            for (BlockPos pos : BlockPos.betweenClosed(core)) {
                var state = level.getBlockState(pos);
                if (state.getDestroySpeed(level, pos) < 0 && !state.getCollisionShape(level, pos).isEmpty()) return last;
            }
            last = next;
        }
        return goal;
    }
}
