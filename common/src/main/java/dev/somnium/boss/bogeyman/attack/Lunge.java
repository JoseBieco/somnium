package dev.somnium.boss.bogeyman.attack;

import java.util.HashSet;
import java.util.Set;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Sai do esconderijo em linha reta, para onde o alvo estava no começo do aviso. */
public final class Lunge implements BogeymanAttack {
    public static final double REACH = 8;
    private static final double SPEED = 1, GRAB = 0.3;
    private static final int RECOVER_TICKS = 10;

    private final Attack kind;
    private final Set<ServerPlayer> grabbed = new HashSet<>();
    private Vec3 way = Vec3.ZERO;
    private int landed = -1;

    /** @param kind o Bote, ou o que encerra o Esconde-esconde */
    public Lunge(Attack kind) { this.kind = kind; }

    @Override
    public void warn(Bogeyman boss, int tick) {
        // As portas se escancaram e ele se ergue lá dentro. Embaixo da cama não cabe em pé: só os botões aparecem.
        if (boss.inside() != null && !boss.inside().isBed()) {
            if (tick == 0) boss.inside().playSound(SomniumSounds.of("entity.hideout.creak"), 1.5F, 1);
            boss.inside().show(Hideout.Mood.CALM);
            boss.show(Bogeyman.Act.EMERGE);
        }
        Vec3 from = boss.inside() == null ? boss.position() : boss.inside().mouth();
        if (tick == 0) {
            var target = boss.target();
            Vec3 aim = target == null ? from.add(Vec3.directionFromRotation(0, boss.getYRot())) : target.position();
            way = new Vec3(aim.x - from.x, 0, aim.z - from.z).normalize();
        }
        boss.face(from.add(way));
        // A linha do bote no chão: dá para ver de que lado sair.
        if (boss.level() instanceof ServerLevel level) for (double at = level.getRandom().nextDouble(); at < REACH; at += 1.5) {
            Vec3 dot = from.add(way.scale(at));
            level.sendParticles(ParticleTypes.SMOKE, true, true, dot.x, dot.y + 0.15, dot.z, 1, 0.1, 0, 0.1, 0);
        }
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (!(boss.level() instanceof ServerLevel level)) return false;
        if (tick == 0) {
            if (boss.inside() != null) boss.leave(boss.inside());
            boss.show(Bogeyman.Act.LUNGE);
            boss.playSound(Bogeyman.sound("leap"), 2, 1);
            boss.dash(way.scale(SPEED));
        }
        if (landed < 0) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(GRAB, 0, GRAB), player -> player.isAlive() && !player.isSpectator()))
                if (grabbed.add(player)) boss.strike(level, player, kind);
            if (tick >= REACH / SPEED || tick > 0 && boss.horizontalCollision) {
                boss.dash(null);
                landed = tick;
            }
        }
        return landed < 0 || tick < landed + RECOVER_TICKS;
    }
}
