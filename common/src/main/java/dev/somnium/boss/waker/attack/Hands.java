package dev.somnium.boss.waker.attack;

import dev.somnium.registry.SomniumSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.somnium.boss.waker.ClockHand;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerAttack;
import dev.somnium.boss.waker.WakerRules;
import dev.somnium.boss.waker.WakerRules.Attack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Ponteiros: do meio do piso, um curto e rasteiro gira para um lado e um longo e alto, para o outro. */
public class Hands implements WakerAttack {
    private static final int TURN = 120;
    private static final double HALF_WIDTH = 0.45, JUMP = 0.45, LEAD = 60;

    private final Set<Entity> byShort = new HashSet<>(), byLong = new HashSet<>();
    private List<ClockHand> hands = List.of();
    private double shortStart, longStart;
    private int way = 1;

    @Override
    public void warn(Waker boss, ServerLevel level, int tick) {
        boss.show(Waker.Act.HANDS);
        boss.glide(boss.center(), WakerRules.warning(Attack.HANDS) - tick);
        if (tick > 0) return;
        boss.playSound(SomniumSounds.of("entity.waker.hands"), 1.5F, 1);
        way = boss.getRandom().nextBoolean() ? 1 : -1;
        var target = boss.target();
        double at = target == null ? 0 : angle(target.position().subtract(boss.center()));
        longStart = at - way * LEAD;
        shortStart = at + way * LEAD * 2;
        hands = List.of(ClockHand.lay(level, boss, false, (float) shortStart), ClockHand.lay(level, boss, true, (float) longStart));
    }

    private static double angle(Vec3 way) { return Math.toDegrees(Math.atan2(way.z, way.x)); }

    @Override
    public boolean run(Waker boss, ServerLevel level, int tick) {
        double before = 360.0 * tick / TURN, now = 360.0 * (tick + 1) / TURN;
        hands.getFirst().turn((float) (shortStart - way * now));
        hands.getLast().turn((float) (longStart + way * now));
        for (var player : boss.targets()) {
            Vec3 out = player.position().subtract(boss.center());
            double far = out.horizontalDistance(), at = angle(out), margin = Math.toDegrees(Math.atan2(HALF_WIDTH, Math.max(far, 0.5)));
            if (far <= ClockHand.SHORT && out.y < JUMP && WakerRules.swept(shortStart - way * before, shortStart - way * now, at, margin) && byShort.add(player)) boss.strike(level, player, Attack.HANDS);
            if (far <= ClockHand.LONG && out.y < ClockHand.TALL && WakerRules.swept(longStart + way * before, longStart + way * now, at, margin) && byLong.add(player)) boss.strike(level, player, Attack.HANDS);
        }
        return tick + 1 < TURN;
    }

    @Override
    public void stop(Waker boss) { hands.forEach(Entity::discard); }
}
