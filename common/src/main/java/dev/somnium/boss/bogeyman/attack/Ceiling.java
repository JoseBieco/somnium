package dev.somnium.boss.bogeyman.attack;

import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanAttack;
import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/** Some no escuro do teto, segue o alvo lá de cima e despenca. Sobre chão aceso, é ele quem se machuca. */
public final class Ceiling implements BogeymanAttack {
    public static final double IMPACT = 2;
    public static final int STUN_TICKS = 60;
    private static final double HEIGHT = 8.4, RISE = 0.8, FOLLOW = 0.4, DROP = 1.1;
    private static final int RISE_TICKS = 20, HOVER_TICKS = 40, LOCK_TICKS = 12, RECOVER_TICKS = 20, FALL_LIMIT = 30;

    private int dropped = -1, landed = -1;

    @Override
    public void warn(Bogeyman boss, int tick) { boss.show(Bogeyman.Act.CLIMB); }

    @Override
    public boolean run(Bogeyman boss, int tick) {
        if (!(boss.level() instanceof ServerLevel level) || boss.box() == null) return false;
        if (landed >= 0) return tick < landed + RECOVER_TICKS;
        var target = boss.target();
        double up = boss.box().center().getY() + 1 + HEIGHT - boss.getY();
        if (tick < RISE_TICKS + HOVER_TICKS) {
            boss.show(tick < RISE_TICKS / 2 ? Bogeyman.Act.CLIMB : Bogeyman.Act.CEILING);
            Vec3 to = target == null || tick < RISE_TICKS / 2 || tick >= RISE_TICKS + HOVER_TICKS - LOCK_TICKS ? Vec3.ZERO : target.position().subtract(boss.position()).multiply(1, 0, 1);
            boss.dash(new Vec3(0, Math.clamp(up, -RISE, RISE), 0).add(to.length() > FOLLOW ? to.normalize().scale(FOLLOW) : to));
            if (target != null) boss.face(target.position());
            if (tick == RISE_TICKS) boss.playSound(Bogeyman.sound("hover"), 2, 1);
            if (tick >= RISE_TICKS) Jack.ring(level, new Vec3(boss.getX(), target == null ? boss.box().center().getY() + 1 : target.getY(), boss.getZ()), IMPACT, 10); // a sombra dele no chão
            return true;
        }
        if (dropped < 0) {
            dropped = tick;
            boss.show(Bogeyman.Act.FALL);
            boss.playSound(Bogeyman.sound("fall"), 2, 1);
        }
        boss.dash(new Vec3(0, -DROP, 0));
        if (!(tick > dropped && boss.verticalCollisionBelow) && tick < dropped + FALL_LIMIT) return true;
        landed = tick;
        boss.dash(null);
        Jack.land(level, boss, IMPACT, Attack.CEILING);
        if (level.getBrightness(LightLayer.BLOCK, boss.blockPosition()) < BogeymanRules.LIT) return true;
        boss.stun(STUN_TICKS);
        boss.playSound(Bogeyman.sound("trapped"), 2, 1);
        return false;
    }
}
