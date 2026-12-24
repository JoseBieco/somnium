package dev.somnium.boss.bogeyman.attack;

import java.util.List;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A Caixa-surpresa: a melodia acelera, para, e ele cai onde o alvo estava quando ela parou. */
public final class Jack implements BogeymanAttack {
    public static final double WAVE = 3;
    private static final List<Integer> NOTES = List.of(0, 8, 15, 21, 26, 30, 33);
    private static final int SILENCE = 34, FLIGHT = 14, RECOVER_TICKS = 18;
    private static final double RISE = 0.7;

    private Vec3 goal = Vec3.ZERO, from = Vec3.ZERO;
    private int landed = -1;

    @Override
    public void warn(Bogeyman boss, int tick) {
        var chest = boss.inside();
        var target = boss.target();
        if (tick == 0 && chest != null) chest.show(Hideout.Mood.STIR);
        int note = NOTES.indexOf(tick);
        if (note >= 0) (chest == null ? boss : chest).playSound(SomniumSounds.of("entity.bogeyman.jingle"), 2, (float) Math.pow(2, new int[] {0, 4, 7, 5, 9, 7, 12}[note] / 12.0));
        if (tick <= SILENCE && target != null) goal = target.position();
        if (tick >= SILENCE && boss.level() instanceof ServerLevel level) ring(level, goal, WAVE, 14);
    }

    /** Onde ele vai cair. */
    static void ring(ServerLevel level, Vec3 center, double radius, int dots) {
        for (int i = 0; i < dots; i++) {
            Vec3 at = center.add(new Vec3(radius, 0, 0).yRot((float) (i * 2 * Math.PI / dots)));
            level.sendParticles(ParticleTypes.SMOKE, true, true, at.x, at.y + 0.15, at.z, 1, 0.05, 0, 0.05, 0);
        }
    }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (!(boss.level() instanceof ServerLevel level)) return false;
        if (tick == 0) {
            var chest = boss.inside();
            if (chest != null) {
                boss.leave(chest);
                boss.setPos(chest.position().add(0, 3.05, 0)); // sai pela tampa
            }
            from = boss.position();
            boss.show(Bogeyman.Act.JACK);
            boss.playSound(Bogeyman.sound("spring"), 2, 1);
        }
        boss.face(goal);
        if (landed < 0) {
            Vec3 way = goal.subtract(from).multiply(1, 0, 1).scale(1.0 / FLIGHT);
            // Sobe e desce na mesma conta: no fim do voo está na altura do alvo, e daí cai até o chão.
            boss.dash(new Vec3(tick < FLIGHT ? way.x : 0, RISE - (2 * RISE + 2 * (from.y - goal.y) / FLIGHT) * tick / (FLIGHT - 1.0) , tick < FLIGHT ? way.z : 0));
            if (tick > 3 && boss.verticalCollisionBelow || tick > 3 * FLIGHT) {
                landed = tick;
                boss.dash(null);
                land(level, boss, WAVE, Attack.JACK);
            }
        }
        return landed < 0 || tick < landed + RECOVER_TICKS;
    }

    /** O tombo: fere quem está no chão em volta, e quem estiver debaixo. */
    static void land(ServerLevel level, Bogeyman boss, double radius, Attack kind) {
        Vec3 at = boss.position();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(radius, 0.5, radius), player -> player.isAlive() && !player.isSpectator()))
            if (player.position().subtract(at).horizontalDistance() <= radius && player.getY() < at.y + 1.5) boss.strike(level, player, kind);
        level.sendParticles(ParticleTypes.POOF, true, true, at.x, at.y + 0.2, at.z, 40, radius / 2, 0.1, radius / 2, 0.05);
        level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_BIG_FALL, boss.getSoundSource(), 2, 0.6F);
    }
}
